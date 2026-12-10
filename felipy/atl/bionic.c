// Bionic symbols libpython needs that bionic_translation lacks
#define _GNU_SOURCE
#include <pthread.h>
#include <sched.h>
#include <stdlib.h>
#include <sys/random.h>

int __register_atfork(void (*prepare)(void), void (*parent)(void), void (*child)(void), void *dso) {
    return pthread_atfork(prepare, parent, child);
}

cpu_set_t *__sched_cpualloc(size_t count) { return calloc(1, CPU_ALLOC_SIZE(count)); }

void __sched_cpufree(cpu_set_t *set) { free(set); }

void arc4random_buf(void *buffer, size_t size) { getrandom(buffer, size, 0); }
