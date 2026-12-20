#include "steps.h"
_Static_assert(sizeof(long) == 8, "This benchmark needs a 64-bit C long.");

static inline long step(long x) {
    return (1664525L * x + 1013904223L) & 0xffffffffL;
}

long step_one(long x) { return step(x); }

long step_eight(long x, long a, long b, long c, long d, long e, long f, long g) {
    return (a * x + b + c + d + e + f + g) & 0xffffffffL;
}

long step_batch(long x, long n) {
    for (long i = 0; i < n; i++) x = step(x);
    return x;
}
