/* Poing! SGB fix — host test for the video frame path
 * (bridge/jni/bridge.cpp).
 *
 * Proves bridge_video accepts a 256x224 Super Game Boy frame
 * (SGB model + borders on) and copies it whole into g_frame,
 * and that the old sizes (160x144 GB, 240x160 GBA) still pass
 * while oversize frames are still dropped. Regression test for
 * the Donkey Kong Land 3 boot hang: under the old 240x160 spike
 * buffer every SGB frame was dropped, g_frame_ready was never
 * set, and the player sat on "Loading..." forever.
 *
 * Host-only: it runs on the build machine, never on the device
 * and never in CI (the CI proves the bridge compiles and links;
 * this proves the frame path itself). bridge.cpp is C++, so the
 * test is C++ and includes it directly to reach the static
 * bridge_video; the core is NOT linked — the retro_* entry
 * points are stubbed below, and the real ra_client.c /
 * sensors.c / rcheevos sources are compiled alongside, exactly
 * as in bridge/jni/CMakeLists.txt.
 *
 * Performance fix 5 (2026-11-14) adds the dirty check to the
 * same harness: frame_is_new() compares g_frame against the
 * last handed-out copy and returns false for an unchanged
 * picture, so the whole JNI/Bitmap/texture copy chain is
 * skipped on static screens. The test drives bridge_video
 * twice with the same picture and expects new-then-unchanged,
 * then changes one pixel and expects new again, then changes
 * geometry and expects new, then forgets the last frame (as
 * nativeUnloadGame does) and expects the same picture to be
 * new again — the next game's first frame can never falsely
 * match the previous game's last one. Run from bridge/tests/:
 *
 *   HOSTINC=host-include
 *   INC="-I$HOSTINC -I../../src/platform/libretro -I../jni \
 *        -I../../deps/rcheevos/include -I../../deps/rcheevos/src \
 *        -I../../deps/rcheevos/src/rcheevos \
 *        -I../../deps/rcheevos/src/rhash \
 *        -I../../deps/rcheevos/src/rapi"
 * (host-include/ carries the two Android headers bridge.cpp
 * needs: a verbatim copy of the NDK's jni.h — it only includes
 * <stdarg.h>/<stdint.h> and is host-safe — plus a minimal
 * host-only stand-in for <android/log.h>. NEVER put the NDK
 * sysroot itself on the include path: its Bionic headers do
 * not compile under host gcc.)
 *   RC="../../deps/rcheevos/src/rc_client.c \
 *       ../../deps/rcheevos/src/rc_compat.c \
 *       ../../deps/rcheevos/src/rc_util.c \
 *       ../../deps/rcheevos/src/rc_version.c \
 *       ../../deps/rcheevos/src/rcheevos/alloc.c \
 *       ../../deps/rcheevos/src/rcheevos/condition.c \
 *       ../../deps/rcheevos/src/rcheevos/condset.c \
 *       ../../deps/rcheevos/src/rcheevos/consoleinfo.c \
 *       ../../deps/rcheevos/src/rcheevos/format.c \
 *       ../../deps/rcheevos/src/rcheevos/lboard.c \
 *       ../../deps/rcheevos/src/rcheevos/memref.c \
 *       ../../deps/rcheevos/src/rcheevos/operand.c \
 *       ../../deps/rcheevos/src/rcheevos/rc_validate.c \
 *       ../../deps/rcheevos/src/rcheevos/richpresence.c \
 *       ../../deps/rcheevos/src/rcheevos/runtime.c \
 *       ../../deps/rcheevos/src/rcheevos/runtime_progress.c \
 *       ../../deps/rcheevos/src/rcheevos/trigger.c \
 *       ../../deps/rcheevos/src/rcheevos/value.c \
 *       ../../deps/rcheevos/src/rhash/aes.c \
 *       ../../deps/rcheevos/src/rhash/cdreader.c \
 *       ../../deps/rcheevos/src/rhash/hash.c \
 *       ../../deps/rcheevos/src/rhash/hash_disc.c \
 *       ../../deps/rcheevos/src/rhash/hash_encrypted.c \
 *       ../../deps/rcheevos/src/rhash/hash_rom.c \
 *       ../../deps/rcheevos/src/rhash/hash_zip.c \
 *       ../../deps/rcheevos/src/rhash/md5.c \
 *       ../../deps/rcheevos/src/rapi/rc_api_common.c \
 *       ../../deps/rcheevos/src/rapi/rc_api_editor.c \
 *       ../../deps/rcheevos/src/rapi/rc_api_info.c \
 *       ../../deps/rcheevos/src/rapi/rc_api_runtime.c \
 *       ../../deps/rcheevos/src/rapi/rc_api_user.c"
 *   gcc -std=c99 -D_GNU_SOURCE -DRC_CLIENT_SUPPORTS_HASH $INC -c \
 *       ../jni/ra_client.c ../jni/sensors.c $RC
 *   g++ -std=c++17 -D_GNU_SOURCE -DRC_CLIENT_SUPPORTS_HASH $INC -c \
 *       video_test.cpp -o video_test.o
 *   g++ video_test.o ra_client.o sensors.o rc_client.o rc_compat.o \
 *       rc_util.o rc_version.o alloc.o condition.o condset.o \
 *       consoleinfo.o format.o lboard.o memref.o operand.o \
 *       rc_validate.o richpresence.o runtime.o runtime_progress.o \
 *       trigger.o value.o aes.o cdreader.o hash.o hash_disc.o \
 *       hash_encrypted.o hash_rom.o hash_zip.o md5.o \
 *       rc_api_common.o rc_api_editor.o rc_api_info.o \
 *       rc_api_runtime.o rc_api_user.o -o video_test -pthread
 *   ./video_test
 */

#include <stdarg.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include "../jni/bridge.cpp"

/* ------------------------------------------------------------------ */
/* Stubs: the core is not linked on the host.                         */
/* ------------------------------------------------------------------ */

extern "C" int __android_log_print(int prio, const char *tag,
                                   const char *fmt, ...) {
    (void)prio;
    (void)tag;
    (void)fmt;
    return 0;
}

extern "C" {

void retro_set_environment(retro_environment_t cb) { (void)cb; }
void retro_set_video_refresh(retro_video_refresh_t cb) { (void)cb; }
void retro_set_audio_sample_batch(retro_audio_sample_batch_t cb) {
    (void)cb;
}
void retro_set_input_poll(retro_input_poll_t cb) { (void)cb; }
void retro_set_input_state(retro_input_state_t cb) { (void)cb; }
void retro_init(void) {}
void retro_deinit(void) {}
void retro_get_system_av_info(struct retro_system_av_info *info) {
    (void)info;
}
void retro_run(void) {}
size_t retro_serialize_size(void) { return 0; }
bool retro_serialize(void *data, size_t len) {
    (void)data;
    (void)len;
    return false;
}
bool retro_unserialize(const void *data, size_t len) {
    (void)data;
    (void)len;
    return false;
}
void retro_cheat_reset(void) {}
void retro_cheat_set(unsigned index, bool enabled, const char *code) {
    (void)index;
    (void)enabled;
    (void)code;
}
bool retro_load_game(const struct retro_game_info *game) {
    (void)game;
    return false;
}
void retro_unload_game(void) {}
void *retro_get_memory_data(unsigned id) {
    (void)id;
    return NULL;
}
size_t retro_get_memory_size(unsigned id) {
    (void)id;
    return 0;
}

} /* extern "C" */

static int g_failures;

#define CHECK(cond) do { \
    if (!(cond)) { \
        printf("FAIL %s:%d: %s\n", __FILE__, __LINE__, #cond); \
        ++g_failures; \
    } \
} while (0)

/* Fill a 256x224 RGB565 source with a padded pitch, putting
 * known colours at the four corners and the centre. The +8
 * texel pad proves the copy honours pitch, not width. */
static void fill_sgb_frame(uint16_t *src, size_t stride) {
    unsigned x, y;
    for (y = 0; y < 224; ++y)
        for (x = 0; x < 256; ++x)
            src[(size_t)y * stride + x] = 0x0000;
    src[0] = 0xF800; /* top-left: pure red */
    src[255] = 0x07E0; /* top-right: pure green */
    src[(size_t)223 * stride + 0] = 0x001F; /* bottom-left: pure blue */
    src[(size_t)223 * stride + 255] = 0xFFFF; /* bottom-right: white */
    src[(size_t)112 * stride + 128] = 0x8410; /* centre: mid grey */
}

static void test_sgb_frame(void) {
    /* The buffer the fix sizes: an SGB frame must fit in it. */
    CHECK(FRAME_MAX_W >= 256);
    CHECK(FRAME_MAX_H >= 224);

    static uint16_t src[224 * (256 + 8)];
    const size_t stride = 256 + 8;
    fill_sgb_frame(src, stride);

    g_frame_ready = false;
    bridge_video(src, 256, 224, stride * sizeof(uint16_t));
    CHECK(g_frame_ready == true);
    CHECK(g_frame_w == 256);
    CHECK(g_frame_h == 224);
    /* RGB565 -> ARGB_8888, channel-expanded (Phase 2 rule). */
    CHECK(g_frame[0] == 0xFFFF0000u);
    CHECK(g_frame[255] == 0xFF00FF00u);
    CHECK(g_frame[(size_t)223 * 256 + 0] == 0xFF0000FFu);
    CHECK(g_frame[(size_t)223 * 256 + 255] == 0xFFFFFFFFu);
    CHECK(g_frame[(size_t)112 * 256 + 128] == 0xFF848284u);
    /* A row past the old 160-row buffer proves the whole frame
     * landed, not just the old region. */
    CHECK(g_frame[(size_t)200 * 256 + 0] == 0xFF000000u);
}

static void test_old_sizes_still_pass(void) {
    static uint16_t src[240 * 160];
    memset(src, 0, sizeof(src));
    src[0] = 0xF800;

    g_frame_ready = false;
    bridge_video(src, 160, 144, 160 * sizeof(uint16_t));
    CHECK(g_frame_ready == true);
    CHECK(g_frame_w == 160);
    CHECK(g_frame_h == 144);
    CHECK(g_frame[0] == 0xFFFF0000u);

    g_frame_ready = false;
    bridge_video(src, 240, 160, 240 * sizeof(uint16_t));
    CHECK(g_frame_ready == true);
    CHECK(g_frame_w == 240);
    CHECK(g_frame_h == 160);
    CHECK(g_frame[0] == 0xFFFF0000u);
}

static void test_oversize_still_drops(void) {
    static uint16_t src[257 * 225];
    memset(src, 0, sizeof(src));

    /* One pixel over in width: dropped, dims untouched. */
    g_frame_ready = false;
    g_frame_w = 123;
    g_frame_h = 456;
    bridge_video(src, 257, 224, 257 * sizeof(uint16_t));
    CHECK(g_frame_ready == false);
    CHECK(g_frame_w == 123);
    CHECK(g_frame_h == 456);

    /* One pixel over in height: dropped, dims untouched. */
    g_frame_ready = false;
    g_frame_w = 123;
    g_frame_h = 456;
    bridge_video(src, 256, 225, 256 * sizeof(uint16_t));
    CHECK(g_frame_ready == false);
    CHECK(g_frame_w == 123);
    CHECK(g_frame_h == 456);
}

static void test_null_and_zero(void) {
    static uint16_t src[256 * 224];
    memset(src, 0, sizeof(src));

    g_frame_ready = false;
    bridge_video(NULL, 256, 224, 256 * sizeof(uint16_t));
    CHECK(g_frame_ready == false);

    g_frame_ready = false;
    bridge_video(src, 0, 224, 256 * sizeof(uint16_t));
    CHECK(g_frame_ready == false);

    g_frame_ready = false;
    bridge_video(src, 256, 0, 256 * sizeof(uint16_t));
    CHECK(g_frame_ready == false);
}

static void test_dirty_detection(void) {
    static uint16_t src[240 * 160];
    memset(src, 0, sizeof(src));
    src[0] = 0xF800;

    /* First frame of a game is always new. */
    g_frame_last_valid = false;
    bridge_video(src, 160, 144, 160 * sizeof(uint16_t));
    CHECK(frame_is_new(g_frame_w, g_frame_h) == true);
    /* Same picture again: not new — the copy chain is skipped. */
    bridge_video(src, 160, 144, 160 * sizeof(uint16_t));
    CHECK(frame_is_new(g_frame_w, g_frame_h) == false);
    /* One pixel changes: new again, then unchanged once more. */
    src[100] = 0x07E0;
    bridge_video(src, 160, 144, 160 * sizeof(uint16_t));
    CHECK(frame_is_new(g_frame_w, g_frame_h) == true);
    bridge_video(src, 160, 144, 160 * sizeof(uint16_t));
    CHECK(frame_is_new(g_frame_w, g_frame_h) == false);
    /* Geometry change: new even though the pixels match. */
    bridge_video(src, 240, 160, 240 * sizeof(uint16_t));
    CHECK(frame_is_new(g_frame_w, g_frame_h) == true);
    bridge_video(src, 240, 160, 240 * sizeof(uint16_t));
    CHECK(frame_is_new(g_frame_w, g_frame_h) == false);
    /* Unload forgets the last frame: the same picture is new
     * again, so a new game's first frame can never falsely
     * match the previous game's last one. */
    g_frame_last_valid = false;
    bridge_video(src, 160, 144, 160 * sizeof(uint16_t));
    CHECK(frame_is_new(g_frame_w, g_frame_h) == true);
}

/* Alpha.35 — the audio DSP: band-limited resampler + GBA tone
 * chain. Replaces the fixed-point linear resampler (performance
 * fix 9) and its pinned 0/68/136 outputs: the resampler is now
 * a windowed-sinc polyphase FIR, so the ramp outputs change
 * (pinned below from the new code), and the spectral proof in
 * test_dsp_proof measures what the pins cannot — fold-back
 * products gone, flat passband, the 10 kHz vs 6.5 kHz answer,
 * the de-mud cut, the limiter ceiling. The proof is the
 * record; the pins are the regression locks.
 */

/* Drain the audio ring into out (up to maxFrames), in order,
 * and return the frame count. */
static int dsp_drain(int16_t *out, int maxFrames) {
    int n = g_audio_count < maxFrames ? g_audio_count : maxFrames;
    for (int i = 0; i < n; ++i) {
        out[i * 2] = g_audio_ring[g_audio_tail * 2];
        out[i * 2 + 1] = g_audio_ring[g_audio_tail * 2 + 1];
        g_audio_tail = (g_audio_tail + 1) & (AUDIO_RING_FRAMES - 1);
    }
    g_audio_count -= n;
    return n;
}

/* Feed in_frames of stereo input through the DSP and capture
 * the output. in_rate/gba select the DSP; tone=false is the
 * resampler-only instrument (the resampler proof's sections
 * and the ramp/wrap tests) — production always runs tone on.
 * The ring is drained between pushes so a long capture never
 * overflows it. A silence flush at the end lets the kernel's
 * 64-frame lookahead (and the biquad ring-down) emerge.
 * Returns the output frame count (<= out_cap). */
static int dsp_run(double in_rate, bool gba, const int16_t *in,
                   int in_frames, int16_t *out, int out_cap,
                   bool tone = true) {
    CHECK(dsp_reset(in_rate, gba, tone));
    g_audio_head = 0;
    g_audio_tail = 0;
    g_audio_count = 0;
    g_audio_overflow = false;
    g_audio_discard.store(false);
    int got = 0;
    const int CH = 1024;
    for (int off = 0; off < in_frames; off += CH) {
        int n = in_frames - off < CH ? in_frames - off : CH;
        bridge_audio_push(in + (size_t)off * 2, (size_t)n);
        got += dsp_drain(out + (size_t)got * 2, out_cap - got);
    }
    static int16_t silence[2048 * 2];
    memset(silence, 0, sizeof(silence));
    for (int k = 0; k < 4; ++k) {
        bridge_audio_push(silence, 2048);
        got += dsp_drain(out + (size_t)got * 2, out_cap - got);
    }
    return got;
}

static void gen_tone(int16_t *buf, int frames, double freq, double amp,
                     double rate) {
    for (int i = 0; i < frames; ++i) {
        double v = amp * sin(2.0 * M_PI * freq * (double)i / rate);
        int16_t s = (int16_t)lround(v * 32767.0);
        buf[i * 2] = s;
        buf[i * 2 + 1] = s;
    }
}

/* Goertzel magnitude at freq Hz over n samples starting at
 * buf (mono: channel ch of the stereo interleave), at sample
 * rate fs. Returns linear peak amplitude: a full-scale sine
 * reads ~1.0. */
static double goertzel(const int16_t *buf, int n, int ch, double freq,
                       double fs) {
    double w = 2.0 * M_PI * freq / fs;
    double cw = cos(w);
    double coeff = 2.0 * cw;
    double s1 = 0.0, s2 = 0.0;
    for (int i = 0; i < n; ++i) {
        double x = (double)buf[i * 2 + ch] / 32768.0;
        double s0 = x + coeff * s1 - s2;
        s2 = s1;
        s1 = s0;
    }
    double real = s1 - s2 * cw;
    double imag = s2 * sin(w);
    return 2.0 * sqrt(real * real + imag * imag) / (double)n;
}

/* Analytic magnitude response of a biquad given its
 * normalised coefficients — the reference the running filter
 * is measured against (the coefficients themselves are pinned
 * against an independent Python computation in
 * test_dsp_biquad_coeffs). */
static double biquad_gain(double b0, double b1, double b2, double a1,
                          double a2, double freq, double fs) {
    double w = 2.0 * M_PI * freq / fs;
    double cw = cos(w), sw = sin(w);
    double cw2 = cos(2.0 * w), sw2 = sin(2.0 * w);
    double nr = b0 + b1 * cw + b2 * cw2;
    double ni = -b1 * sw - b2 * sw2;
    double dr = 1.0 + a1 * cw + a2 * cw2;
    double di = -a1 * sw - a2 * sw2;
    return sqrt((nr * nr + ni * ni) / (dr * dr + di * di));
}

/* The OLD linear interpolator, reimplemented here as the
 * negative control: the spectral proof must SEE fold-back
 * through it (a loud spur), so a pass on the new path means
 * the filter removed it — not that the measurement is blind.
 * Same shape as the removed bridge_audio_push: Q16.16
 * position, lerp between prev and cur, 48 kHz out. */
static int old_lerp_run(double in_rate, const int16_t *in, int in_frames,
                        int16_t *out, int out_cap) {
    int32_t step = (int32_t)(in_rate * 65536.0 / 48000.0);
    if (step < 1)
        step = 1;
    int32_t pos = 0;
    int16_t prev = 0;
    int have_prev = 0;
    int got = 0;
    for (int i = 0; i < in_frames && got < out_cap; ++i) {
        int16_t cur = in[i * 2];
        if (!have_prev) {
            prev = cur;
            have_prev = 1;
            pos = 0;
            continue;
        }
        while (pos < 65536 && got < out_cap) {
            int32_t v = (int32_t)(prev +
                (int)(((int64_t)(cur - prev) * pos) >> 16));
            out[got * 2] = (int16_t)v;
            out[got * 2 + 1] = (int16_t)v;
            ++got;
            pos += step;
        }
        pos -= 65536;
        prev = cur;
    }
    return got;
}

static void test_dsp_resample_ramp(void) {
    /* 65536 Hz in (GBA), 48000 Hz out, resampler only (tone
     * bypass — the GBA flag is off AND tone is off, so no
     * tone chain; alpha.37 added the GB tone chain to the
     * gba=false path, and the resampler pins belong to the
     * resampler alone). A ramp: 100 input frames, L = R =
     * windowed-sinc interpolation of the ramp — pinned from
     * the new code (the old 0/68/136 were the linear
     * interpolator's). The output lags the input by the
     * kernel's 64-frame lookahead, so only the tail of the
     * ramp emerges before the silence flush; the peak output
     * is the ramp's end. */
    static int16_t in[200];
    for (int i = 0; i < 100; ++i) {
        in[i * 2] = (int16_t)(i * 100);
        in[i * 2 + 1] = (int16_t)(i * 100);
    }
    static int16_t out[1024 * 2];
    int got = dsp_run(65536.0, false, in, 100, out, 1024, false);
    /* The ramp yields ~26 outputs; the silence flush fills
     * the capture to its 1024 cap. */
    CHECK(got == 1024);
    /* Rising through the ramp region — the windowed sinc
     * rings by ~1 LSB, so allow a 2-LSB dip — then the flush
     * decays. The peak is the ramp's end PLUS the Gibbs
     * overshoot of the sharp FIR on the ramp's abrupt end
     * (~10% for this kernel): the ramp value (9900) must be
     * reached, and the overshoot must stay bounded. The
     * first outputs are pinned (tolerance 2 — the kernel is
     * floating-point, so a cross-libm ulp may move them a
     * least-significant bit; an algorithmic change moves
     * them by tens). */
    int peak = 0;
    for (int i = 0; i < got; ++i) {
        if (out[i * 2] > peak)
            peak = out[i * 2];
    }
    CHECK(peak >= 9800 && peak <= 11500);
    CHECK(out[0] >= 7 - 2 && out[0] <= 7 + 2);
    CHECK(out[2] >= 135 - 2 && out[2] <= 135 + 2);
    CHECK(out[4] >= 274 - 2 && out[4] <= 274 + 2);
    for (int i = 1; i < 20 && i < got; ++i)
        CHECK(out[i * 2] >= out[(i - 1) * 2] - 2);
    printf("video_test: dsp ramp ok (got %d, peak %d, first %d %d %d)\n",
           got, peak, out[0], out[2], out[4]);
}

static void test_dsp_discard_and_wrap(void) {
    /* Discard: the batch is dropped without resampling, the
     * count does not move, and the DSP stream resets so the
     * next batch re-syncs cleanly (in_idx back to 0). */
    CHECK(dsp_reset(65536.0, false, false));
    g_audio_head = 0;
    g_audio_tail = 0;
    g_audio_count = 0;
    g_audio_overflow = false;
    g_audio_discard.store(false);
    static int16_t in[200];
    for (int i = 0; i < 100; ++i) {
        in[i * 2] = (int16_t)(i * 100);
        in[i * 2 + 1] = (int16_t)(i * 100);
    }
    bridge_audio_push(in, 100);
    int count_before = g_audio_count;
    CHECK(count_before > 0);
    g_audio_discard.store(true);
    bridge_audio_push(in, 100);
    CHECK(g_audio_count == count_before);
    CHECK(g_dsp_in_idx == 0);
    g_audio_discard.store(false);
    bridge_audio_push(in, 100);
    CHECK(g_audio_count > count_before);

    /* Ring wrap at 48000 Hz in: the kernel is the delta
     * (scale 1, integer phases), so output k is input k, but
     * delayed by the 64-frame lookahead — 20000 frames in
     * are 19936 outputs into a 16384-frame ring, which fills,
     * drops the oldest, and both ends wrap to 3552. The
     * oldest surviving frame is output 3552, value
     * (3552 % 50) * 100 = 200. */
    CHECK(dsp_reset(48000.0, false, false));
    g_audio_head = 0;
    g_audio_tail = 0;
    g_audio_count = 0;
    g_audio_overflow = false;
    static int16_t saw[40000];
    for (int i = 0; i < 20000; ++i) {
        saw[i * 2] = (int16_t)((i % 50) * 100);
        saw[i * 2 + 1] = (int16_t)((i % 50) * 100);
    }
    bridge_audio_push(saw, 20000);
    CHECK(g_audio_count == AUDIO_RING_FRAMES);
    CHECK(g_audio_overflow == true);
    CHECK(g_audio_head == 3552);
    CHECK(g_audio_tail == 3552);
    CHECK(g_audio_ring[g_audio_tail * 2] == 200);
    printf("video_test: dsp discard+wrap ok (ring full %d, head/tail %d)\n",
           g_audio_count, g_audio_head);
}

static void test_dsp_one_pole_off(void) {
    /* The bridge answers GET_VARIABLE for all 17 core keys
     * (the core requires an answer for every key), but the
     * low-pass entry must stay "disabled": the bridge DSP is
     * the only filter, never stacked. The Kotlin UI no longer
     * offers the key at all (alpha.35). */
    bool found = false;
    for (size_t i = 0;
         i < sizeof(kCoreOptionDefaults) / sizeof(kCoreOptionDefaults[0]);
         ++i) {
        if (strcmp(kCoreOptionDefaults[i].key,
                   "mgba_audio_low_pass_filter") == 0) {
            found = true;
            CHECK(strcmp(kCoreOptionDefaults[i].value, "disabled") == 0);
        }
    }
    CHECK(found == true);
}

static void test_dsp_biquad_coeffs(void) {
    /* RBJ cookbook coefficients, pinned against an
     * independent Python computation (same formulas, separate
     * code): if the C++ coefficient code drifts, this fails.
     * Tolerances are 1e-9 — the formulas are exact, only
     * floating-point rounding differs. */
    DspBiquad b;
    dsp_biquad_lowpass(&b, 10000.0, 1.0 / sqrt(2.0), 48000.0);
    CHECK(fabs(b.b0 - 0.220194700273) < 1e-9);
    CHECK(fabs(b.b1 - 0.440389400546) < 1e-9);
    CHECK(fabs(b.b2 - 0.220194700273) < 1e-9);
    CHECK(fabs(b.a1 - (-0.307566359792)) < 1e-9);
    CHECK(fabs(b.a2 - 0.188345160884) < 1e-9);
    dsp_biquad_lowpass(&b, 6500.0, 1.0 / sqrt(2.0), 48000.0);
    CHECK(fabs(b.b0 - 0.111206347699) < 1e-9);
    CHECK(fabs(b.b1 - 0.222412695398) < 1e-9);
    CHECK(fabs(b.b2 - 0.111206347699) < 1e-9);
    CHECK(fabs(b.a1 - (-0.860972132069)) < 1e-9);
    CHECK(fabs(b.a2 - 0.305797522865) < 1e-9);
    /* Alpha.37 — the GB/GBC cutoff, 9 kHz, same independent
     * Python computation. */
    dsp_biquad_lowpass(&b, 9000.0, 1.0 / sqrt(2.0), 48000.0);
    CHECK(fabs(b.b0 - 0.186694333116) < 1e-9);
    CHECK(fabs(b.b1 - 0.373388666233) < 1e-9);
    CHECK(fabs(b.b2 - 0.186694333116) < 1e-9);
    CHECK(fabs(b.a1 - (-0.462938025291)) < 1e-9);
    CHECK(fabs(b.a2 - 0.209715357757) < 1e-9);
    dsp_biquad_peaking(&b, 300.0, 0.7, -2.0, 48000.0);
    CHECK(fabs(b.b0 - 0.993726056109) < 1e-9);
    CHECK(fabs(b.b1 - (-1.937495821300)) < 1e-9);
    CHECK(fabs(b.b2 - 0.945264656761) < 1e-9);
    CHECK(fabs(b.a1 - (-1.937495821300)) < 1e-9);
    CHECK(fabs(b.a2 - 0.938990712870) < 1e-9);
    printf("video_test: dsp biquad coeffs ok\n");
}

/* The host spectral proof (alpha.35): the record the 10 kHz
 * decision rests on. Every measurement is a tone through the
 * real DSP path (dsp_run -> bridge_audio_push), read back
 * with a Goertzel over a settled 1-second window (200 ms in,
 * after the filter settles). Amplitudes are linear peak, 1.0
 * is full scale; dB figures are 20*log10(measured / input).
 * The proof prints its numbers — a pass with no numbers
 * printed is a broken proof, not a pass. */
static void test_dsp_proof(void) {
    static int16_t in[262144 * 2]; /* 2 s at 131072 Hz */
    static int16_t out[131072 * 2]; /* >2 s at 48000 Hz */
    static int16_t old_out[131072 * 2];
    const double kDb = 20.0 / log(10.0);

    /* (a) Resampler flatness, GBA rate, resampler only: the
     * passband must be flat to 15 kHz. */
    const double flat_freqs[] = {1000.0, 5000.0, 10000.0, 15000.0};
    for (int k = 0; k < 4; ++k) {
        double f = flat_freqs[k];
        gen_tone(in, 131072, f, 0.5, 65536.0);
        int got = dsp_run(65536.0, false, in, 131072, out, 131072, false);
        CHECK(got > 90000);
        double m = goertzel(out + 9600 * 2, 48000, 0, f, 48000.0);
        double db = kDb * log(m / 0.5);
        printf("video_test: dsp proof flatness %.0f Hz: %+.2f dB\n", f, db);
        CHECK(fabs(db) < 0.2);
    }

    /* (b) Fold-back. A 20 kHz tone at the GBA rate: through
     * the old lerp its 45.5 kHz image aliases to 2.5 kHz —
     * the control must show it loud. Through the new FIR
     * the 2.5 kHz spur must be below -60 dBFS and the 20 kHz
     * fundamental intact. A 30 kHz tone must not alias to
     * 18 kHz above -60 dBFS either. */
    gen_tone(in, 131072, 20000.0, 0.5, 65536.0);
    int old_got = old_lerp_run(65536.0, in, 131072, old_out, 131072);
    CHECK(old_got > 90000);
    double old_spur = goertzel(old_out + 9600 * 2, 48000, 0, 2464.0, 48000.0);
    double old_spur_db = kDb * log(old_spur / 0.5);
    printf("video_test: dsp proof OLD lerp 20 kHz spur at 2464 Hz: %.1f dBFS\n",
           old_spur_db);
    CHECK(old_spur_db > -40.0); /* the control sees fold-back */
    int got = dsp_run(65536.0, false, in, 131072, out, 131072, false);
    CHECK(got > 90000);
    double spur = goertzel(out + 9600 * 2, 48000, 0, 2464.0, 48000.0);
    double spur_db = kDb * log(spur / 0.5);
    double fund = goertzel(out + 9600 * 2, 48000, 0, 20000.0, 48000.0);
    double fund_db = kDb * log(fund / 0.5);
    printf("video_test: dsp proof NEW 20 kHz spur at 2464 Hz: %.1f dBFS, "
           "fundamental %+.2f dB\n", spur_db, fund_db);
    CHECK(spur_db < -60.0);
    CHECK(fabs(fund_db) < 0.5);
    gen_tone(in, 131072, 30000.0, 0.5, 65536.0);
    old_got = old_lerp_run(65536.0, in, 131072, old_out, 131072);
    double old_alias = goertzel(old_out + 9600 * 2, 48000, 0, 18000.0, 48000.0);
    printf("video_test: dsp proof OLD lerp 30 kHz alias at 18 kHz: %.1f dBFS\n",
           kDb * log(old_alias / 0.5));
    CHECK(kDb * log(old_alias / 0.5) > -40.0);
    got = dsp_run(65536.0, false, in, 131072, out, 131072, false);
    double alias = goertzel(out + 9600 * 2, 48000, 0, 18000.0, 48000.0);
    double alias_db = kDb * log(alias / 0.5);
    printf("video_test: dsp proof NEW 30 kHz alias at 18 kHz: %.1f dBFS\n",
           alias_db);
    CHECK(alias_db < -60.0);

    /* (b2) Same checks at the GB rate (131072 Hz in): the
     * table is a different ratio (375/1024), so the rate
     * path gets its own measurement — flat at 1 kHz and
     * 10 kHz, and a 30 kHz tone must not alias to 18 kHz. */
    const double gb_freqs[] = {1000.0, 10000.0};
    for (int k = 0; k < 2; ++k) {
        double f = gb_freqs[k];
        gen_tone(in, 262144, f, 0.5, 131072.0);
        got = dsp_run(131072.0, false, in, 262144, out, 131072, false);
        CHECK(got > 90000);
        double m = goertzel(out + 9600 * 2, 48000, 0, f, 48000.0);
        double db = kDb * log(m / 0.5);
        printf("video_test: dsp proof GB rate flatness %.0f Hz: %+.2f dB\n",
               f, db);
        CHECK(fabs(db) < 0.2);
    }
    gen_tone(in, 262144, 30000.0, 0.5, 131072.0);
    got = dsp_run(131072.0, false, in, 262144, out, 131072, false);
    alias = goertzel(out + 9600 * 2, 48000, 0, 18000.0, 48000.0);
    alias_db = kDb * log(alias / 0.5);
    printf("video_test: dsp proof GB rate 30 kHz alias at 18 kHz: %.1f dBFS\n",
           alias_db);
    CHECK(alias_db < -60.0);

    /* (c) Biquad response, full GBA chain, at -20 dBFS (the
     * limiter is transparent there, so the measurement reads
     * the two biquads). Tones against the analytic RBJ
     * response for the 10 kHz lowpass and the -2 dB peaking
     * section combined. */
    DspBiquad lp, pk;
    dsp_biquad_lowpass(&lp, 10000.0, 1.0 / sqrt(2.0), 48000.0);
    dsp_biquad_peaking(&pk, 300.0, 0.7, -2.0, 48000.0);
    const double chain_freqs[] = {1000.0, 5000.0, 8000.0, 10000.0, 12000.0,
                                  15000.0};
    for (int k = 0; k < 6; ++k) {
        double f = chain_freqs[k];
        gen_tone(in, 131072, f, 0.1, 65536.0);
        got = dsp_run(65536.0, true, in, 131072, out, 131072);
        double m = goertzel(out + 9600 * 2, 48000, 0, f, 48000.0);
        double want = biquad_gain(lp.b0, lp.b1, lp.b2, lp.a1, lp.a2, f,
                                  48000.0) *
                      biquad_gain(pk.b0, pk.b1, pk.b2, pk.a1, pk.a2, f,
                                  48000.0);
        double db = kDb * log(m / (0.1 * want));
        printf("video_test: dsp proof GBA chain %.0f Hz: %+.2f dB vs RBJ\n",
               f, db);
        CHECK(fabs(db) < 0.5);
    }

    /* The 10 kHz vs 6.5 kHz comparison (analytic, from the
     * pinned coefficients): 10 kHz keeps materially more
     * top end — brighter — with identical (absent) spurs
     * from (b), so 10 kHz ships and 6.5 kHz is the fallback. */
    DspBiquad lp65;
    dsp_biquad_lowpass(&lp65, 6500.0, 1.0 / sqrt(2.0), 48000.0);
    double g10_15 = biquad_gain(lp.b0, lp.b1, lp.b2, lp.a1, lp.a2, 15000.0,
                                48000.0);
    double g65_15 = biquad_gain(lp65.b0, lp65.b1, lp65.b2, lp65.a1, lp65.a2,
                                15000.0, 48000.0);
    double g10_8 = biquad_gain(lp.b0, lp.b1, lp.b2, lp.a1, lp.a2, 8000.0,
                               48000.0);
    double g65_8 = biquad_gain(lp65.b0, lp65.b1, lp65.b2, lp65.a1, lp65.a2,
                               8000.0, 48000.0);
    printf("video_test: dsp proof 10k vs 6.5k: 8 kHz %+.2f vs %+.2f dB, "
           "15 kHz %+.2f vs %+.2f dB\n",
           kDb * log(g10_8), kDb * log(g65_8), kDb * log(g10_15),
           kDb * log(g65_15));
    CHECK(kDb * log(g10_15 / g65_15) > 5.0);

    /* (d) De-mud: 300 Hz at -2 dB, 1 kHz near 0 dB — same
     * full-chain measurement, analytic reference. */
    const double demud_freqs[] = {300.0, 1000.0};
    for (int k = 0; k < 2; ++k) {
        double f = demud_freqs[k];
        gen_tone(in, 131072, f, 0.1, 65536.0);
        got = dsp_run(65536.0, true, in, 131072, out, 131072);
        double m = goertzel(out + 9600 * 2, 48000, 0, f, 48000.0);
        double want = biquad_gain(lp.b0, lp.b1, lp.b2, lp.a1, lp.a2, f,
                                  48000.0) *
                      biquad_gain(pk.b0, pk.b1, pk.b2, pk.a1, pk.a2, f,
                                  48000.0);
        double db = kDb * log(m / (0.1 * want));
        printf("video_test: dsp proof de-mud %.0f Hz: %+.2f dB vs RBJ "
               "(want -2 dB at 300 Hz)\n", f, db);
        CHECK(fabs(db) < 0.5);
    }

    /* (e) Limiter. Transparent at -20 dBFS: a 1 kHz tone
     * through the full chain reads the analytic response
     * (already proven in (c)/(d) — here the point is the
     * level, not the shape). Ceiling: a full-scale 1 kHz
     * tone peaks at <= -1 dBFS and never touches the rails. */
    gen_tone(in, 131072, 1000.0, 1.0, 65536.0);
    got = dsp_run(65536.0, true, in, 131072, out, 131072);
    double peak = 0.0;
    int rails = 0;
    for (int i = 9600; i < 9600 + 48000 && i < got; ++i) {
        double v = fabs((double)out[i * 2] / 32768.0);
        if (v > peak)
            peak = v;
        if (out[i * 2] == 32767 || out[i * 2] == -32768)
            ++rails;
    }
    printf("video_test: dsp proof limiter ceiling: peak %.4f (%.2f dBFS), "
           "rail samples %d\n", peak, kDb * log(peak), rails);
    CHECK(peak <= 0.8913);
    CHECK(peak >= 0.65);
    CHECK(rails == 0);
    printf("video_test: dsp proof ok\n");
}

/* Alpha.37 — the GB/GBC proof: the 9 kHz chain is the intended
 * Butterworth (not harsher, not duller), and the headroom
 * decision for the limiter.
 *
 * (a) Response: tones at -20 dBFS through the full GB chain
 * (resampler + 9 kHz lowpass, GB rate) against the analytic
 * RBJ response. "Not harsh" here means the cutoff is where
 * the held research put it: flat where the music lives
 * (-0.28 dB at 5 kHz), -3 dB at 9 kHz, rolling above — a
 * mismatch either way (a higher cutoff, or extra rolloff
 * from the resampler) fails the 0.5 dB band.
 *
 * (b) Headroom: worst-case GB-native signals at 0.99
 * amplitude (square waves are the GB's primary voice; the
 * noise channel is the fourth voice) through the full GB
 * chain. 0.99 keeps the input itself off the rails, so any
 * output sample at +/-32767 is the chain overshooting and
 * hard-clipping — the clamp engaging. THE DECISION (from
 * the first run of this proof, before the limiter went
 * in): the chain clipped — 600 rails on a 100 Hz square,
 * 2432 at 440 Hz, 6000 at 1 kHz, 24000 at 4 kHz (three per
 * square edge: the lowpass overshooting the resampler's
 * Gibbs overshoot); sine and noise never railed, and a
 * 0.5-amplitude square never railed either. So the tanh
 * limiter is IN (same -1 dBFS as the GBA chain), and this
 * section now proves the ceiling instead: every worst-case
 * signal peaks at or below -1 dBFS with zero rails. A
 * 0.5-amplitude 4 kHz square rides along as the
 * realistic-level check: game audio is not full-scale,
 * and it must never clip.
 *
 * Every measurement prints its numbers — a pass with no
 * numbers printed is a broken proof, not a pass. */
static void gen_square(int16_t *buf, int frames, double freq, double amp,
                       double rate) {
    for (int i = 0; i < frames; ++i) {
        double ph = fmod((double)i * freq / rate, 1.0);
        double v = (ph < 0.5) ? amp : -amp;
        int16_t s = (int16_t)lround(v * 32767.0);
        buf[i * 2] = s;
        buf[i * 2 + 1] = s;
    }
}

static void gen_noise(int16_t *buf, int frames, double amp) {
    uint32_t x = 0x12345678u; /* fixed seed: deterministic */
    for (int i = 0; i < frames; ++i) {
        x ^= x << 13;
        x ^= x >> 17;
        x ^= x << 5;
        double v = ((double)(x >> 8) / 16777216.0) * 2.0 - 1.0;
        int16_t s = (int16_t)lround(v * amp * 32767.0);
        buf[i * 2] = s;
        buf[i * 2 + 1] = s;
    }
}

/* Peak (linear, 1.0 is full scale) and rail-sample count over
 * a settled 1-second window of out. */
static void gb_headroom(const int16_t *out, int got, double *peak_out,
                        int *rails_out) {
    double peak = 0.0;
    int rails = 0;
    for (int i = 9600; i < 9600 + 48000 && i < got; ++i) {
        double v = fabs((double)out[i * 2] / 32768.0);
        if (v > peak)
            peak = v;
        if (out[i * 2] == 32767 || out[i * 2] == -32768)
            ++rails;
    }
    *peak_out = peak;
    *rails_out = rails;
}

static void test_dsp_proof_gb(void) {
    static int16_t in[262144 * 2]; /* 2 s at 131072 Hz */
    static int16_t out[131072 * 2]; /* >2 s at 48000 Hz */
    const double kDb = 20.0 / log(10.0);

    /* (a) GB chain response vs the analytic 9 kHz RBJ. */
    DspBiquad lp9;
    dsp_biquad_lowpass(&lp9, 9000.0, 1.0 / sqrt(2.0), 48000.0);
    const double gb_freqs[] = {1000.0, 3000.0, 5000.0, 8000.0, 9000.0,
                               12000.0};
    for (int k = 0; k < 6; ++k) {
        double f = gb_freqs[k];
        gen_tone(in, 262144, f, 0.1, 131072.0);
        int got = dsp_run(131072.0, false, in, 262144, out, 131072);
        CHECK(got > 90000);
        double m = goertzel(out + 9600 * 2, 48000, 0, f, 48000.0);
        double want = biquad_gain(lp9.b0, lp9.b1, lp9.b2, lp9.a1, lp9.a2,
                                  f, 48000.0);
        double db = kDb * log(m / (0.1 * want));
        printf("video_test: dsp proof GB chain %.0f Hz: %+.2f dB vs RBJ\n",
               f, db);
        CHECK(fabs(db) < 0.5);
    }

    /* (b) Headroom: worst-case signals at 0.99 amplitude. */
    const double sq_freqs[] = {100.0, 440.0, 1000.0, 4000.0};
    for (int k = 0; k < 4; ++k) {
        double f = sq_freqs[k];
        gen_square(in, 262144, f, 0.99, 131072.0);
        int got = dsp_run(131072.0, false, in, 262144, out, 131072);
        CHECK(got > 90000);
        double peak;
        int rails;
        gb_headroom(out, got, &peak, &rails);
        printf("video_test: dsp proof GB headroom square %.0f Hz: "
               "peak %.4f (%.2f dBFS), rail samples %d\n",
               f, peak, kDb * log(peak), rails);
        CHECK(rails == 0);
        CHECK(peak <= 0.8913); /* limiter ceiling, -1 dBFS */
    }
    gen_tone(in, 262144, 1000.0, 0.99, 131072.0);
    int got = dsp_run(131072.0, false, in, 262144, out, 131072);
    double peak;
    int rails;
    gb_headroom(out, got, &peak, &rails);
    printf("video_test: dsp proof GB headroom sine 1000 Hz: peak %.4f "
           "(%.2f dBFS), rail samples %d\n",
           peak, kDb * log(peak), rails);
    CHECK(rails == 0);
    CHECK(peak <= 0.8913); /* limiter ceiling, -1 dBFS */
    gen_noise(in, 262144, 0.99);
    got = dsp_run(131072.0, false, in, 262144, out, 131072);
    gb_headroom(out, got, &peak, &rails);
    printf("video_test: dsp proof GB headroom noise: peak %.4f (%.2f "
           "dBFS), rail samples %d\n",
           peak, kDb * log(peak), rails);
    CHECK(rails == 0);
    CHECK(peak <= 0.8913); /* limiter ceiling, -1 dBFS */
    /* Realistic level: a 4 kHz square at 0.5 amplitude must
     * never clip. */
    gen_square(in, 262144, 4000.0, 0.5, 131072.0);
    got = dsp_run(131072.0, false, in, 262144, out, 131072);
    gb_headroom(out, got, &peak, &rails);
    printf("video_test: dsp proof GB headroom square 4000 Hz at 0.5: "
           "peak %.4f (%.2f dBFS), rail samples %d\n",
           peak, kDb * log(peak), rails);
    CHECK(rails == 0);
    printf("video_test: dsp proof GB ok\\n");
}

int main(void) {
    g_frame = (uint32_t *)calloc((size_t)FRAME_MAX_W * FRAME_MAX_H,
                                 sizeof(uint32_t));
    if (!g_frame) {
        printf("video_test: g_frame calloc failed\n");
        return EXIT_FAILURE;
    }
    g_frame_last = (uint32_t *)calloc((size_t)FRAME_MAX_W * FRAME_MAX_H,
                                      sizeof(uint32_t));
    if (!g_frame_last) {
        printf("video_test: g_frame_last calloc failed\n");
        return EXIT_FAILURE;
    }

    test_sgb_frame();
    test_old_sizes_still_pass();
    test_oversize_still_drops();
    test_null_and_zero();
    test_dirty_detection();
    test_dsp_resample_ramp();
    test_dsp_discard_and_wrap();
    test_dsp_one_pole_off();
    test_dsp_biquad_coeffs();
    test_dsp_proof();
    test_dsp_proof_gb();

    free(g_frame);
    g_frame = NULL;
    free(g_frame_last);
    g_frame_last = NULL;

    if (g_failures) {
        printf("video_test: %d FAILURES\n", g_failures);
        return EXIT_FAILURE;
    }
    printf("video_test: all checks passed\n");
    return EXIT_SUCCESS;
}
