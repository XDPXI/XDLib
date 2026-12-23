package com.example;

/** Runs only on a client. Server plugins do not use it. */
public class MyModClient implements Runnable {
  @Override
  public void run() {
    MyMod.LOG.info("Client started");
  }
}
