package trafficsystem;

import java.util.PriorityQueue;

public class Lane extends Thread {

    private String laneName;
    private PriorityQueue<Vehicle> queue;
    private boolean green;

    public Lane(String laneName) {
        this.laneName = laneName;
        this.queue = new PriorityQueue<>();
        this.green = false;
    }

    public synchronized void addVehicle(Vehicle v) {
        queue.add(v);
        LoggerUtil.log(v + " added to " + laneName);
        notifyAll();
    }

    public synchronized void setGreen(boolean status) {
        green = status;
        notifyAll();
    }

    public synchronized int getVehicleCount() {
        return queue.size();
    }

    public String getLaneName() {
        return laneName;
    }

    @Override
    public void run() {

        while (true) {
            synchronized (this) {
                try {
                    while (!green || queue.isEmpty()) {
                        wait();
                    }

                    Vehicle v = queue.poll();
                    LoggerUtil.log(laneName + " passed: " + v);

                    Thread.sleep(1000);

                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
        }
    }
}