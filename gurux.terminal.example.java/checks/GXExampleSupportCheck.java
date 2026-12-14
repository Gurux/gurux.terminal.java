// --------------------------------------------------------------------------
// Gurux Ltd
//
// Copyright (c) Gurux Ltd.
//
// This file is part of Gurux Device Framework.
//
// Commit: $Format:%H$
// Date:   $Format:%cI$
//
// This software is available under either of the following licenses:
//
// 1. GNU General Public License, version 2 only (GPL-2.0-only).
//    See the LICENSE file included with this distribution.
//
// 2. A commercial license granted by Gurux Ltd under a separate written
//    agreement. Use under this option requires a valid commercial license
//    and is governed by the terms of that agreement.
//
// If you have not obtained a commercial license from Gurux Ltd,
// use of this software is governed by GPL-2.0-only.
//
// Commercial licensing: https://www.gurux.fi/
//
// SPDX-License-Identifier: GPL-2.0-only OR LicenseRef-Gurux-Commercial
// --------------------------------------------------------------------------

package gurux.terminal.example.java;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/** Dependency-free checks for example UI dispatch and packaged resources. */
public final class GXExampleSupportCheck {
    /** Prevents construction of the standalone checks. */
    private GXExampleSupportCheck() { }

    /**
     * Checks nonblocking future observation, ordered background work and fallback.
     * @param args unused command line arguments
     * @throws Exception if a check fails or exceeds its deadline
     */
    public static void main(final String[] args) throws Exception {
        GXExampleSupport support = new GXExampleSupport(new JPanel());
        CountDownLatch release = new CountDownLatch(1);
        Locale previous = Locale.getDefault(Locale.Category.DISPLAY);
        try {
            CompletableFuture<Void> pending = new CompletableFuture<>();
            CountDownLatch observed = new CountDownLatch(1);
            AtomicBoolean callbackOnUi = new AtomicBoolean();
            SwingUtilities.invokeAndWait(() -> support.observe(pending, () -> {
                callbackOnUi.set(SwingUtilities.isEventDispatchThread());
                observed.countDown();
            }));
            require(!pending.isDone(), "Observing an incomplete future must return to the UI");
            pending.complete(null);
            require(observed.await(5, TimeUnit.SECONDS) && callbackOnUi.get(),
                    "Future completion must reach the event dispatch thread");

            AtomicReference<Thread> worker = new AtomicReference<>();
            List<Integer> order = new ArrayList<>();
            AtomicBoolean callbacksOnUi = new AtomicBoolean(true);
            CountDownLatch completed = new CountDownLatch(3);
            for (int index = 0; index != 3; ++index) {
                final int item = index;
                support.execute(() -> {
                    worker.set(Thread.currentThread());
                    release.await(5, TimeUnit.SECONDS);
                    return item;
                }, result -> {
                    callbacksOnUi.compareAndSet(true, SwingUtilities.isEventDispatchThread());
                    order.add(result);
                    completed.countDown();
                });
            }
            // A queued UI action must execute while the first modem operation waits.
            SwingUtilities.invokeAndWait(() -> require(!SwingUtilities.isEventDispatchThread()
                    || completed.getCount() == 3, "UI remains responsive during modem I/O"));
            release.countDown();
            require(completed.await(5, TimeUnit.SECONDS), "All queued modem work must complete");
            require(callbacksOnUi.get(), "Modem results must be delivered on the UI thread");
            require(worker.get() != null && !worker.get().getName().startsWith("AWT-EventQueue"),
                    "Modem work must run outside the UI thread");
            require(order.equals(Arrays.asList(0, 1, 2)), "Modem operations must retain queue order");

            Locale.setDefault(Locale.Category.DISPLAY, Locale.forLanguageTag("zz-ZZ"));
            require("Open".equals(GXExampleSupport.message("LabelOpen")),
                    "Unsupported locales must use the packaged English fallback");
            String failure = GXExampleSupport.message("OperationFailed", "test");
            require(failure.contains("test") && !failure.contains("{0}"),
                    "Numbered message arguments must be formatted");
        } finally {
            release.countDown();
            support.close();
            Locale.setDefault(Locale.Category.DISPLAY, previous);
        }
    }

    /**
     * Fails immediately when an expected property does not hold.
     * @param condition expected invariant
     * @param message diagnostic identifying the failed check
     * @throws AssertionError if the condition is false
     */
    private static void require(final boolean condition, final String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}