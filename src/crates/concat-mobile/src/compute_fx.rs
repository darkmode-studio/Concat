// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 darkmode-studio

//! Ping-pong `wgpu` compute shader pipeline for multi-pass separable video
//! effects (blur, glow, warmth, vignette) inside a single command encoder.

use wgpu::util::DeviceExt;

/// 16-byte aligned GPU uniform block matching `EffectParams` in `effects_compute.wgsl`.
#[repr(C)]
#[derive(Clone, Copy, Debug)]
pub struct EffectUniforms {
    pub dims: [u32; 4],
    pub grading: [f32; 4],
}

impl EffectUniforms {
    pub fn new(width: u32, height: u32, pass_index: u32, radius_px: u32, intensity: f32, warmth: f32, vignette: f32, time_sec: f32) -> Self {
        Self {
            dims: [width, height, pass_index, radius_px],
            grading: [intensity, warmth, vignette, time_sec],
        }
    }

    pub fn as_bytes(&self) -> &[u8] {
        // SAFETY: `EffectUniforms` is `#[repr(C)]` with plain `u32`/`f32` fields and no padding holes.
        unsafe {
            std::slice::from_raw_parts(
                (self as *const Self).cast::<u8>(),
                std::mem::size_of::<Self>(),
            )
        }
    }
}

/// Reusable ping-pong compute pipeline (`buf_a <-> buf_b`) for separable GPU passes.
pub struct PingPongComputeFx {
    pipeline: wgpu::ComputePipeline,
    uniform_buf: wgpu::Buffer,
    buf_a: wgpu::Buffer,
    buf_b: wgpu::Buffer,
    bind_groups: [wgpu::BindGroup; 2],
    capacity_pixels: usize,
}

impl PingPongComputeFx {
    pub fn new(device: &wgpu::Device, width: u32, height: u32) -> Self {
        let capacity_pixels = (width.max(1) as usize) * (height.max(1) as usize);
        let byte_len = (capacity_pixels * std::mem::size_of::<u32>()) as u64;

        let shader = device.create_shader_module(wgpu::ShaderModuleDescriptor {
            label: Some("concat-effects-compute-shader"),
            source: wgpu::ShaderSource::Wgsl(include_str!("effects_compute.wgsl").into()),
        });

        let layout = device.create_bind_group_layout(&wgpu::BindGroupLayoutDescriptor {
            label: Some("concat-effects-compute-layout"),
            entries: &[
                wgpu::BindGroupLayoutEntry {
                    binding: 0,
                    visibility: wgpu::ShaderStages::COMPUTE,
                    ty: wgpu::BindingType::Buffer {
                        ty: wgpu::BufferBindingType::Uniform,
                        has_dynamic_offset: false,
                        min_binding_size: None,
                    },
                    count: None,
                },
                wgpu::BindGroupLayoutEntry {
                    binding: 1,
                    visibility: wgpu::ShaderStages::COMPUTE,
                    ty: wgpu::BindingType::Buffer {
                        ty: wgpu::BufferBindingType::Storage { read_only: true },
                        has_dynamic_offset: false,
                        min_binding_size: None,
                    },
                    count: None,
                },
                wgpu::BindGroupLayoutEntry {
                    binding: 2,
                    visibility: wgpu::ShaderStages::COMPUTE,
                    ty: wgpu::BindingType::Buffer {
                        ty: wgpu::BufferBindingType::Storage { read_only: false },
                        has_dynamic_offset: false,
                        min_binding_size: None,
                    },
                    count: None,
                },
            ],
        });

        let init_uniforms = EffectUniforms::new(width, height, 0, 0, 1.0, 0.0, 0.0, 0.0);
        let uniform_buf = device.create_buffer_init(&wgpu::util::BufferInitDescriptor {
            label: Some("concat-effects-uniforms"),
            contents: init_uniforms.as_bytes(),
            usage: wgpu::BufferUsages::UNIFORM | wgpu::BufferUsages::COPY_DST,
        });

        let storage_usage = wgpu::BufferUsages::STORAGE
            | wgpu::BufferUsages::COPY_DST
            | wgpu::BufferUsages::COPY_SRC;

        let buf_a = device.create_buffer(&wgpu::BufferDescriptor {
            label: Some("concat-effects-ping"),
            size: byte_len,
            usage: storage_usage,
            mapped_at_creation: false,
        });
        let buf_b = device.create_buffer(&wgpu::BufferDescriptor {
            label: Some("concat-effects-pong"),
            size: byte_len,
            usage: storage_usage,
            mapped_at_creation: false,
        });

        let make_group = |src: &wgpu::Buffer, dst: &wgpu::Buffer, label: &str| {
            device.create_bind_group(&wgpu::BindGroupDescriptor {
                label: Some(label),
                layout: &layout,
                entries: &[
                    wgpu::BindGroupEntry {
                        binding: 0,
                        resource: uniform_buf.as_entire_binding(),
                    },
                    wgpu::BindGroupEntry {
                        binding: 1,
                        resource: src.as_entire_binding(),
                    },
                    wgpu::BindGroupEntry {
                        binding: 2,
                        resource: dst.as_entire_binding(),
                    },
                ],
            })
        };

        let bind_groups = [
            make_group(&buf_a, &buf_b, "concat-effects-a-to-b"),
            make_group(&buf_b, &buf_a, "concat-effects-b-to-a"),
        ];

        let pipeline_layout = device.create_pipeline_layout(&wgpu::PipelineLayoutDescriptor {
            label: Some("concat-effects-pipeline-layout"),
            bind_group_layouts: &[&layout],
            push_constant_ranges: &[],
        });

        let pipeline = device.create_compute_pipeline(&wgpu::ComputePipelineDescriptor {
            label: Some("concat-effects-compute-pipeline"),
            layout: Some(&pipeline_layout),
            module: &shader,
            entry_point: Some("separable_fx"),
            compilation_options: Default::default(),
            cache: None,
        });

        Self {
            pipeline,
            uniform_buf,
            buf_a,
            buf_b,
            bind_groups,
            capacity_pixels,
        }
    }

    pub fn capacity_pixels(&self) -> usize {
        self.capacity_pixels
    }

    /// Encodes a 2-pass separable effect (horizontal A->B, vertical B->A) in a single command encoder.
    /// Final output lands back in `buf_a`.
    pub fn encode_two_pass(
        &self,
        queue: &wgpu::Queue,
        encoder: &mut wgpu::CommandEncoder,
        width: u32,
        height: u32,
        radius_px: u32,
        intensity: f32,
        warmth: f32,
        vignette: f32,
        time_sec: f32,
    ) {
        let total = (width as usize) * (height as usize);
        if total == 0 || total > self.capacity_pixels {
            return;
        }
        let groups = (total as u32).div_ceil(64);

        let pass0 = EffectUniforms::new(width, height, 0, radius_px, intensity, warmth, vignette, time_sec);
        queue.write_buffer(&self.uniform_buf, 0, pass0.as_bytes());
        {
            let mut cpass = encoder.begin_compute_pass(&wgpu::ComputePassDescriptor {
                label: Some("concat-fx-pass-h"),
                timestamp_writes: None,
            });
            cpass.set_pipeline(&self.pipeline);
            cpass.set_bind_group(0, &self.bind_groups[0], &[]);
            cpass.dispatch_workgroups(groups, 1, 1);
        }

        let pass1 = EffectUniforms::new(width, height, 1, radius_px, intensity, warmth, vignette, time_sec);
        queue.write_buffer(&self.uniform_buf, 0, pass1.as_bytes());
        {
            let mut cpass = encoder.begin_compute_pass(&wgpu::ComputePassDescriptor {
                label: Some("concat-fx-pass-v"),
                timestamp_writes: None,
            });
            cpass.set_pipeline(&self.pipeline);
            cpass.set_bind_group(0, &self.bind_groups[1], &[]);
            cpass.dispatch_workgroups(groups, 1, 1);
        }
    }

    pub fn input_buffer(&self) -> &wgpu::Buffer {
        &self.buf_a
    }

    pub fn output_buffer(&self) -> &wgpu::Buffer {
        &self.buf_a
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn effect_uniforms_are_32_bytes_aligned() {
        assert_eq!(std::mem::size_of::<EffectUniforms>(), 32);
        let u = EffectUniforms::new(1920, 1080, 0, 4, 1.0, 0.2, 0.1, 1.5);
        assert_eq!(u.as_bytes().len(), 32);
    }
}
