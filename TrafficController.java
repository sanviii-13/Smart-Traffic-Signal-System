package trafficsystem;

public class TrafficController extends Thread {

    private Lane[] lanes;

    public TrafficController(Lane[] lanes) {
        this.lanes = lanes;
    }

    @Override
    public void run() {

        int index = 0;

        while (true) {
            try {
                // Set all lanes red
                for (Lane lane : lanes) {
                    lane.setGreen(false);
                }

                // Current lane green
                Lane currentLane = lanes[index];
                currentLane.setGreen(true);

                LoggerUtil.log("GREEN SIGNAL -> " + currentLane.getLaneName());

                // Wait 5 seconds
                Thread.sleep(5000);

                // Next lane
                index = (index + 1) % lanes.length;

            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }
}