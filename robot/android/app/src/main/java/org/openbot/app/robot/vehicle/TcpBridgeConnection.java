package org.openbot.app.robot.vehicle;

import static java.nio.charset.StandardCharsets.UTF_8;

import android.content.Context;
import android.content.Intent;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import org.openbot.app.robot.utils.Constants;
import timber.log.Timber;

public class TcpBridgeConnection {

  public static final String ACTION_TCP_CONNECTION_CHANGED = "TcpBridgeConnection.CONNECTION_CHANGED";
  public static final String EXTRA_CONNECTED = "connected";

  public interface LineListener {
    void onLineReceived(String line);
  }

  private final Context context;
  private final LocalBroadcastManager localBroadcastManager;
  private final ExecutorService executor;
  private final ExecutorService ioExecutor;
  private final AtomicBoolean userRequestedDisconnect = new AtomicBoolean(false);
  private final AtomicBoolean connected = new AtomicBoolean(false);

  private volatile String host = "127.0.0.1";
  private volatile int port = 8096;
  private volatile Socket socket;
  private volatile BufferedWriter writer;
  private LineListener lineListener;

  public TcpBridgeConnection(Context context) {
    this.context = context.getApplicationContext();
    localBroadcastManager = LocalBroadcastManager.getInstance(this.context);
    executor = Executors.newSingleThreadExecutor(r -> new Thread(r, "tcp-bridge"));
    ioExecutor = Executors.newCachedThreadPool(r -> new Thread(r, "tcp-bridge-io"));
  }

  public void setLineListener(LineListener listener) {
    this.lineListener = listener;
  }

  public boolean isConnected() {
    return connected.get();
  }

  public void connect(String host, int port) {
    this.host = host;
    this.port = port;
    userRequestedDisconnect.set(false);
    executor.execute(this::connectLoop);
  }

  public void disconnect() {
    userRequestedDisconnect.set(true);
    closeSocket();
    setConnected(false);
  }

  public void sendRaw(String payload) {
    if (!connected.get() || writer == null) {
      return;
    }
    ioExecutor.execute(
        () -> {
          try {
            synchronized (this) {
              if (writer != null) {
                writer.write(payload);
                writer.flush();
              }
            }
          } catch (IOException e) {
            Timber.w(e, "TCP bridge write failed");
            handleDisconnect();
          }
        });
  }

  private void connectLoop() {
    while (!userRequestedDisconnect.get()) {
      if (connected.get()) {
        try {
          Thread.sleep(500);
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
          return;
        }
        continue;
      }
      try {
        openSocket();
      } catch (IOException e) {
        Timber.d("TCP bridge connect failed (%s:%d): %s", host, port, e.getMessage());
        setConnected(false);
        sleepBeforeRetry();
      }
    }
  }

  private void openSocket() throws IOException {
    Socket newSocket = new Socket();
    newSocket.connect(new InetSocketAddress(host, port), 3_000);
    newSocket.setTcpNoDelay(true);
    newSocket.setKeepAlive(true);
    BufferedWriter newWriter =
        new BufferedWriter(new OutputStreamWriter(newSocket.getOutputStream(), UTF_8));
    BufferedReader reader =
        new BufferedReader(new InputStreamReader(newSocket.getInputStream(), UTF_8));
    socket = newSocket;
    writer = newWriter;
    setConnected(true);
    ioExecutor.execute(() -> readLoop(reader));
  }

  private void readLoop(BufferedReader reader) {
    try {
      String line;
      while ((line = reader.readLine()) != null && connected.get()) {
        String trimmed = line.trim();
        if (trimmed.isEmpty()) {
          continue;
        }
        if (lineListener != null) {
          lineListener.onLineReceived(trimmed);
        }
        Intent intent = new Intent(Constants.DEVICE_ACTION_DATA_RECEIVED);
        intent.putExtra("data", trimmed);
        localBroadcastManager.sendBroadcast(intent);
      }
    } catch (IOException e) {
      if (connected.get()) {
        Timber.d("TCP bridge read ended: %s", e.getMessage());
      }
    } finally {
      handleDisconnect();
    }
  }

  private void handleDisconnect() {
    closeSocket();
    if (!userRequestedDisconnect.get()) {
      setConnected(false);
      sleepBeforeRetry();
    }
  }

  private void closeSocket() {
    synchronized (this) {
      if (writer != null) {
        try {
          writer.close();
        } catch (IOException ignored) {
        }
        writer = null;
      }
      if (socket != null) {
        try {
          socket.close();
        } catch (IOException ignored) {
        }
        socket = null;
      }
    }
  }

  private void sleepBeforeRetry() {
    try {
      Thread.sleep(1500);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }

  private void setConnected(boolean value) {
    boolean changed = connected.getAndSet(value) != value;
    if (!changed) {
      return;
    }
    Intent intent = new Intent(ACTION_TCP_CONNECTION_CHANGED);
    intent.putExtra(EXTRA_CONNECTED, value);
    localBroadcastManager.sendBroadcast(intent);
    context.sendBroadcast(intent);
    Timber.i("TCP bridge %s (%s:%d)", value ? "connected" : "disconnected", host, port);
  }

  public void shutdown() {
    disconnect();
    executor.shutdownNow();
    ioExecutor.shutdownNow();
  }
}