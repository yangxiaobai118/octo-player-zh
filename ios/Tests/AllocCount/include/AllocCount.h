#ifndef SOULCOLD_ALLOC_COUNT_H
#define SOULCOLD_ALLOC_COUNT_H

// Counts the calls into the C allocator made on the calling thread between arm and disarm, for
// tests that prove code allocates nothing (the render thread's blend session). Only on Linux with
// glibc, where the test binary's own malloc family takes the place of the C library's and hands
// each call on; elsewhere nothing is counted and supported answers 0.

int soulcold_alloc_supported(void);
void soulcold_alloc_arm(void);
long soulcold_alloc_disarm(void);

#endif
