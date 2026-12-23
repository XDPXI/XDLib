package com.example;

import dev.xdpxi.xdlib.api.v7.Log;

/** Shared by every target. Targets for Forge 1.16.5 and older compile with Java 8. */
public class MyMod implements Runnable {
  public static final Log LOG = Log.create("mymod");

  @Override
  public void run() {
    LOG.info("{}", Greeting.text());
  }
}
