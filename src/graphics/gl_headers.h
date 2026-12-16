#pragma once

#if defined(__EMSCRIPTEN__) || defined(__ANDROID__)
#define GM8RUNNER_USE_GLES3 1
#include <GLES3/gl3.h>
#else
#define GM8RUNNER_USE_GLES3 0
#include <glad/gl.h>
#endif
