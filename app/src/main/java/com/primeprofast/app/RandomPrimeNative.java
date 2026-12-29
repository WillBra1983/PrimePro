package com.primeprofast.app;

/** Separate native engine, loaded only when the random-prime card uses it. */
final class RandomPrimeNative {
    static { System.loadLibrary("ppf_random_primes"); }
    private RandomPrimeNative() {}

    static native boolean start(int bits, int quantity, int threads, String file, boolean certified);
    static native boolean done();
    static native String status();
    static native String result();
    static native void cancel();
}
