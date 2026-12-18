package com.lostly.campus.data.local;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Reads the current value of a LiveData in a test. Use it with InstantTaskExecutorRule. */
public final class LiveDataTestUtil {
    private LiveDataTestUtil() { }

    @SuppressWarnings("unchecked")
    public static <T> T getOrAwaitValue(LiveData<T> liveData) throws InterruptedException {
        Object[] value = new Object[1];
        CountDownLatch latch = new CountDownLatch(1);
        Observer<T> observer = new Observer<T>() {
            @Override
            public void onChanged(T changed) {
                value[0] = changed;
                latch.countDown();
                liveData.removeObserver(this);
            }
        };
        liveData.observeForever(observer);
        if (!latch.await(2, TimeUnit.SECONDS)) {
            liveData.removeObserver(observer);
            throw new AssertionError("The LiveData never got a value.");
        }
        return (T) value[0];
    }
}
