struct EffectParams {
    // x: width, y: height, z: pass_index (0 = horizontal, 1 = vertical), w: radius_px
    dims: vec4<u32>,
    // x: intensity, y: warmth, z: vignette, w: time_sec
    grading: vec4<f32>,
};

@group(0) @binding(0) var<uniform> params: EffectParams;
@group(0) @binding(1) var<storage, read> src_pixels: array<u32>;
@group(0) @binding(2) var<storage, read_write> dst_pixels: array<u32>;

fn unpack_rgba(p: u32) -> vec4<f32> {
    return vec4<f32>(
        f32(p & 0xFFu),
        f32((p >> 8u) & 0xFFu),
        f32((p >> 16u) & 0xFFu),
        f32((p >> 24u) & 0xFFu)
    ) / 255.0;
}

fn pack_rgba(c: vec4<f32>) -> u32 {
    let q = vec4<u32>(clamp(c * 255.0 + 0.5, vec4<f32>(0.0), vec4<f32>(255.0)));
    return q.r | (q.g << 8u) | (q.b << 16u) | (q.a << 24u);
}

@compute @workgroup_size(64)
fn separable_fx(@builtin(global_invocation_id) gid: vec3<u32>) {
    let w = params.dims.x;
    let h = params.dims.y;
    let total = w * h;
    let idx = gid.x;
    if (idx >= total) {
        return;
    }

    let x = i32(idx % w);
    let y = i32(idx / w);
    let horizontal = params.dims.z == 0u;
    let radius = i32(min(params.dims.w, 8u));

    var acc = vec4<f32>(0.0);
    var weight_sum = 0.0;

    for (var k = -radius; k <= radius; k = k + 1) {
        let sx = clamp(x + select(0, k, horizontal), 0, i32(w) - 1);
        let sy = clamp(y + select(k, 0, horizontal), 0, i32(h) - 1);
        let w_k = exp(-f32(k * k) / max(f32(radius * radius) * 0.5, 0.5));
        acc = acc + unpack_rgba(src_pixels[u32(sy) * w + u32(sx)]) * w_k;
        weight_sum = weight_sum + w_k;
    }

    var color = acc / max(weight_sum, 1e-5);
    if (!horizontal) {
        let warmth = params.grading.y;
        color.r = clamp(color.r * (1.0 + warmth * 0.18), 0.0, 1.0);
        color.b = clamp(color.b * (1.0 - warmth * 0.20), 0.0, 1.0);
        let uv = (vec2<f32>(f32(x), f32(y)) / vec2<f32>(f32(w), f32(h))) * 2.0 - 1.0;
        let vig = 1.0 - params.grading.z * dot(uv, uv) * 0.35;
        color = vec4<f32>(color.rgb * clamp(vig, 0.0, 1.0), color.a);
    }

    dst_pixels[idx] = pack_rgba(color);
}
