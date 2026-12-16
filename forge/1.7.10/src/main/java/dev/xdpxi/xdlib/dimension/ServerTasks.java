package dev.xdpxi.xdlib.dimension;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * Minecraft 1.7.10 has no way to run code on the server thread from another thread. This queue runs
 * tasks at the end of a server tick, and runs delayed tasks after a number of ticks.
 */
public final class ServerTasks {
  private static final List<Runnable> NOW = new ArrayList<Runnable>();
  private static final List<Runnable> LATER = new ArrayList<Runnable>();
  private static final List<Long> DUE = new ArrayList<Long>();
  private static long ticks;
  private static volatile Thread serverThread;
  private static boolean hooked;

  private ServerTasks() {}

  static synchronized void hook() {
    if (hooked) return;
    hooked = true;
    FMLCommonHandler.instance().bus().register(new ServerTasks());
  }

  static void setServerThread(Thread t) {
    serverThread = t;
  }

  static boolean onServerThread() {
    return Thread.currentThread() == serverThread;
  }

  /** Runs at the end of the next server tick. */
  static void execute(Runnable r) {
    synchronized (NOW) {
      NOW.add(r);
    }
  }

  /** Runs after {@code delay} ticks. Server thread only. */
  static void later(int delay, Runnable r) {
    synchronized (LATER) {
      DUE.add(ticks + delay);
      LATER.add(r);
    }
  }

  @SubscribeEvent
  public void onTick(TickEvent.ServerTickEvent e) {
    if (e.phase != TickEvent.Phase.END) return;
    ticks++;
    List<Runnable> run = new ArrayList<Runnable>();
    synchronized (NOW) {
      run.addAll(NOW);
      NOW.clear();
    }
    synchronized (LATER) {
      for (int i = 0; i < DUE.size(); i++) {
        if (DUE.get(i) <= ticks) {
          DUE.remove(i);
          run.add(LATER.remove(i));
          i--;
        }
      }
    }
    for (Runnable r : run) r.run();
  }
}
