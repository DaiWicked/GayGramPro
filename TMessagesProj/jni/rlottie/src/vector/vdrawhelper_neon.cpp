#if defined(__ARM_NEON__) || defined(__ARM64_NEON__) || defined(USE_ARM_NEON)

#include "vdrawhelper.h"

// NDK 27 no longer ships GNU as, and the old pixman ARM assembly uses GAS-only
// macro syntax that LLVM's integrated assembler rejects. Provide the two solid
// fill helpers in portable C++ instead; rlottie only calls these two entry points.
extern "C" void pixman_composite_src_n_8888_asm_neon(int32_t w, int32_t h,
                                                     uint32_t *dst,
                                                     int32_t   dst_stride,
                                                     uint32_t  src)
{
    for (int32_t y = 0; y < h; ++y) {
        uint32_t *row = dst + static_cast<size_t>(y) * dst_stride;
        for (int32_t x = 0; x < w; ++x) {
            row[x] = src;
        }
    }
}

extern "C" void pixman_composite_over_n_8888_asm_neon(int32_t w, int32_t h,
                                                      uint32_t *dst,
                                                      int32_t   dst_stride,
                                                      uint32_t  src)
{
    const uint32_t ialpha = 255u - (src >> 24);
    for (int32_t y = 0; y < h; ++y) {
        uint32_t *row = dst + static_cast<size_t>(y) * dst_stride;
        for (int32_t x = 0; x < w; ++x) {
            row[x] = src + BYTE_MUL(row[x], ialpha);
        }
    }
}

void memfill32(uint32_t *dest, uint32_t value, int length)
{
    pixman_composite_src_n_8888_asm_neon(length, 1, dest, length, value);
}

void comp_func_solid_SourceOver_neon(uint32_t *dest, int length, uint32_t color,
                                     uint32_t const_alpha)
{
    if (const_alpha != 255) color = BYTE_MUL(color, const_alpha);

    pixman_composite_over_n_8888_asm_neon(length, 1, dest, length, color);
}
#endif
