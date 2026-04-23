package trafficsystem;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.PriorityQueue;

public class TrafficGUI extends JFrame {

    public TrafficGUI() {

        setTitle("Smart Traffic Signal Control System");
        setSize(950, 950);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        TrafficPanel panel = new TrafficPanel();
        add(panel, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        bottom.setBackground(new Color(30, 30, 30));

        JLabel label = new JLabel("Ambulance From:");
        label.setForeground(Color.WHITE);

        String[] roads = {"North", "East", "South", "West"};
        JComboBox<String> roadBox = new JComboBox<>(roads);
        JButton ambulanceBtn = new JButton("Add Ambulance");
        ambulanceBtn.setFocusPainted(false);

        ambulanceBtn.addActionListener(e -> {
            String road = (String) roadBox.getSelectedItem();
            panel.addAmbulance(road);
        });

        bottom.add(label);
        bottom.add(roadBox);
        bottom.add(ambulanceBtn);

        add(bottom, BorderLayout.SOUTH);

        setVisible(true);

        new SignalThread(panel).start();
        new AnimationThread(panel).start();
    }
}

/* ================= PANEL ================= */

class TrafficPanel extends JPanel {

    private final ArrayList<VehicleSprite> vehicles = new ArrayList<>();
    private final PriorityQueue<VehicleSprite> emergencyQueue =
            new PriorityQueue<>(Comparator.comparingInt(v -> v.priority));

    private final String[] order = {"North", "East", "South", "West"};

    private int signalIndex = 0;
    String greenRoad = "North";
    int countdown = 10;
    String signalState = "GREEN";

    boolean emergencyMode = false;
    String emergencyRoad = "";
    int emergencyCountdown = 5;

    String pausedRoad = "";
    int pausedCountdown = 0;
    String pausedState = "GREEN";
    public TrafficPanel() {
        vehicles.add(new VehicleSprite("North", false));
        vehicles.add(new VehicleSprite("East", false));
        vehicles.add(new VehicleSprite("South", false));
        vehicles.add(new VehicleSprite("West", false));
    }

    public synchronized void rotateSignal() {

        if (!emergencyQueue.isEmpty()) {
            greenRoad = emergencyQueue.peek().direction;
            notifyAll();
            return;
        }

        signalIndex = (signalIndex + 1) % 4;
        greenRoad = order[signalIndex];

        String msg = "Green Signal: " + greenRoad;
        LoggerUtil.log(msg);
        DatabaseLogger.save(msg);

        notifyAll();
    }

    public synchronized void addAmbulance(String road) {

        VehicleSprite amb = new VehicleSprite(road, true);
        emergencyQueue.add(amb);
        vehicles.add(amb);

        // Freeze current state immediately
        pausedRoad = greenRoad;
        pausedCountdown = countdown;
        pausedState = signalState;

        emergencyRoad = road;
        emergencyMode = true;

        repaint();      // update UI instantly
    }
    public synchronized void updateVehicles() {

        ArrayList<VehicleSprite> newVehicles = new ArrayList<>();
        Iterator<VehicleSprite> it = vehicles.iterator();

        while (it.hasNext()) {

            VehicleSprite v = it.next();
            VehicleSprite front = getFrontVehicle(v);

            boolean allowMove;

            if (emergencyMode) {
                allowMove = v.ambulance && v.direction.equals(emergencyRoad);
            } else {
                allowMove = greenRoad.equals(v.direction);
            }

            v.move(allowMove, front);

            if (v.finished()) {

                if (v.ambulance && !emergencyQueue.isEmpty()) {
                    emergencyQueue.poll();
                }

                it.remove();

                if (!v.ambulance) {
                    newVehicles.add(new VehicleSprite(v.direction, false));
                }
            }
        }

        vehicles.addAll(newVehicles);
    }

    private VehicleSprite getFrontVehicle(VehicleSprite current) {

        VehicleSprite nearest = null;
        int minDist = Integer.MAX_VALUE;

        for (VehicleSprite other : vehicles) {

            if (other == current) continue;
            if (!other.direction.equals(current.direction)) continue;

            int dist = current.distanceTo(other);

            if (dist > 0 && dist < minDist) {
                minDist = dist;
                nearest = other;
            }
        }
        return nearest;
    }

    @Override
    protected synchronized void paintComponent(Graphics g) {

        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        int sim = 800;
        int offsetX = (w - sim) / 2;
        int offsetY = (h - sim) / 2;

        GradientPaint bg = new GradientPaint(0, 0,
                new Color(80, 180, 90),
                w, h,
                new Color(40, 120, 50));

        g2.setPaint(bg);
        g2.fillRect(0, 0, w, h);

        g2.setColor(new Color(45, 45, 45));
     // Wider roads
        g2.fillRect(offsetX + 250, 0, 300, h);
        g2.fillRect(0, offsetY + 250, w, 300);
        

        g2.setColor(new Color(110, 110, 110));
        g2.fillOval(offsetX + 255, offsetY + 255, 290, 290);

        g2.setColor(new Color(160, 160, 160));
        g2.fillOval(offsetX + 315, offsetY + 315, 170, 170);

        drawZebra(g2, offsetX + 285, offsetY + 230, 230, 35);
        drawZebra(g2, offsetX + 285, offsetY + 535, 230, 35);
        drawVerticalZebra(g2, offsetX + 230, offsetY + 285, 35, 230);
        drawVerticalZebra(g2, offsetX + 535, offsetY + 285, 35, 230);

        g2.setColor(Color.WHITE);

     // Vertical road -> 3 lanes
     for (int i = 0; i < h; i += 40) {
         g2.fillRect(offsetX + 350, i, 4, 20);
         g2.fillRect(offsetX + 450, i, 4, 20);
     }

     // Horizontal road -> 3 lanes
     for (int i = 0; i < w; i += 40) {
         g2.fillRect(i, offsetY + 350, 20, 4);
         g2.fillRect(i, offsetY + 450, 20, 4);
     }

        drawSignal(g2, offsetX + 550, offsetY + 190, greenRoad.equals("North"), 180);
        drawSignal(g2, offsetX + 575, offsetY + 550, greenRoad.equals("East"), 270);
        drawSignal(g2, offsetX + 220, offsetY + 575, greenRoad.equals("South"), 0);
        drawSignal(g2, offsetX + 190, offsetY + 220, greenRoad.equals("West"), 90);


        g2.setColor(new Color(0, 0, 0, 170));
        g2.fillRoundRect(offsetX + 10, offsetY + 10, 250, 50, 20, 20);

        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 22));
        int shownTime = emergencyMode ? emergencyCountdown : countdown;
        g2.drawString(signalState + ": " + greenRoad + " (" + shownTime + "s)", offsetX + 25, offsetY + 42);
        for (VehicleSprite v : vehicles) {
            v.draw(g2, offsetX, offsetY);
        }
    }

    private void drawZebra(Graphics2D g2, int x, int y, int w, int h) {
        g2.setColor(Color.WHITE);
        for (int i = 0; i < w; i += 20)
            g2.fillRect(x + i, y, 10, h);
    }

    private void drawVerticalZebra(Graphics2D g2, int x, int y, int w, int h) {
        g2.setColor(Color.WHITE);
        for (int i = 0; i < h; i += 20)
            g2.fillRect(x, y + i, w, 10);
    }

    private void drawSignal(Graphics2D g2, int x, int y, boolean green, int angle) {

        AffineTransform old = g2.getTransform();
        g2.rotate(Math.toRadians(angle), x + 15, y + 35);

        // Black signal body
        g2.setColor(Color.BLACK);
        g2.fillRoundRect(x, y, 32, 78, 10, 10);

        // Light at top
        if (green && signalState.equals("GREEN")) {
            g2.setColor(Color.GREEN);
        } else if (green && signalState.equals("YELLOW")) {
            g2.setColor(Color.YELLOW);
        } else {
            g2.setColor(Color.RED);
        }

        g2.fillOval(x + 8, y + 8, 16, 16);

        // Countdown below light (inside box)
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Arial", Font.BOLD, 14));

        String time;

        if (green) {
            if (emergencyMode && greenRoad.equals(emergencyRoad)) {
                time = String.valueOf(emergencyCountdown);
            } else {
                time = String.valueOf(countdown);
            }
        } else {
            time = "0";
        }
        g2.drawString(time, x + 10, y + 48);

        // Pole
        g2.setColor(Color.GRAY);
        g2.fillRect(x + 13, y + 78, 6, 18);

        g2.setTransform(old);
    }
}

/* ================= VEHICLE ================= */

class VehicleSprite {

    int x, y;
    int speed = 3;
    int priority = 5;

    String direction;
    boolean ambulance;
    boolean crossed = false;

    private final int normalGap = 55;

    public VehicleSprite(String direction, boolean ambulance) {

        this.direction = direction;
        this.ambulance = ambulance;

        if (ambulance) {
            speed = 5;
            priority = 1;
        }

        switch (direction) {

        case "North":
            x = ambulance ? 400 : 320;
            y = -70;
            break;

        case "East":
            x = 880;
            y = ambulance ? 400 : 320;
            break;

        case "South":
            x = ambulance ? 400 : 480;
            y = 880;
            break;

        case "West":
            x = -70;
            y = ambulance ? 400 : 480;
            break;
    }
    }

    public void move(boolean green, VehicleSprite front) {

    	if (!ambulance && front != null && distanceTo(front) <= normalGap)
    	    return;

        final int NORTH_STOP = 140;
        final int EAST_STOP  = 610;
        final int SOUTH_STOP = 610;
        final int WEST_STOP  = 140;

        switch (direction) {

            case "North":
                if (!crossed) {
                    if (green || y < NORTH_STOP) y += speed;
                    if (y >= NORTH_STOP && green) crossed = true;
                } else y += speed;
                break;

            case "East":
                if (!crossed) {
                    if (green || x > EAST_STOP) x -= speed;
                    if (x <= EAST_STOP && green) crossed = true;
                } else x -= speed;
                break;

            case "South":
                if (!crossed) {
                    if (green || y > SOUTH_STOP) y -= speed;
                    if (y <= SOUTH_STOP && green) crossed = true;
                } else y -= speed;
                break;

            case "West":
                if (!crossed) {
                    if (green || x < WEST_STOP) x += speed;
                    if (x >= WEST_STOP && green) crossed = true;
                } else x += speed;
                break;
        }
    }

    public int distanceTo(VehicleSprite other) {

        switch (direction) {
            case "North": return other.y - this.y;
            case "South": return this.y - other.y;
            case "East":  return this.x - other.x;
            case "West":  return other.x - this.x;
        }
        return Integer.MAX_VALUE;
    }

    public boolean finished() {

        switch (direction) {
            case "North": return y > 1150;
            case "East":  return x < -250;
            case "South": return y < -250;
            case "West":  return x > 1150;
        }

        return false;
    }

    public void draw(Graphics2D g2, int ox, int oy) {

        int dx = x + ox;
        int dy = y + oy;

        if (ambulance) g2.setColor(Color.WHITE);
        else g2.setColor(new Color(0, 220, 255));

        if (direction.equals("North") || direction.equals("South"))
            g2.fillRoundRect(dx, dy, 40, 65, 12, 12);
        else
            g2.fillRoundRect(dx, dy, 65, 40, 12, 12);

        g2.setColor(Color.BLACK);

        if (direction.equals("North") || direction.equals("South")) {
            g2.fillOval(dx - 3, dy + 8, 8, 8);
            g2.fillOval(dx + 35, dy + 8, 8, 8);
            g2.fillOval(dx - 3, dy + 48, 8, 8);
            g2.fillOval(dx + 35, dy + 48, 8, 8);
        } else {
            g2.fillOval(dx + 8, dy - 3, 8, 8);
            g2.fillOval(dx + 48, dy - 3, 8, 8);
            g2.fillOval(dx + 8, dy + 35, 8, 8);
            g2.fillOval(dx + 48, dy + 35, 8, 8);
        }

        if (ambulance) {
            g2.setColor(Color.RED);

            if (direction.equals("North") || direction.equals("South"))
                g2.drawString("+", dx + 15, dy + 35);
            else
                g2.drawString("+", dx + 28, dy + 24);
        }
    }
}

/* ================= THREADS ================= */

class SignalThread extends Thread {

    private final TrafficPanel panel;

    public SignalThread(TrafficPanel panel) {
        this.panel = panel;
    }

    @Override
    public void run() {

        while (true) {
            try {

                // 🚑 Immediate Emergency Check
                if (panel.emergencyMode) {

                    panel.greenRoad = panel.emergencyRoad;
                    panel.signalState = "GREEN";

                    for (int i = 5; i >= 1; i--) {
                        panel.emergencyCountdown = i;
                        panel.repaint();
                        Thread.sleep(1000);
                    }

                    // Resume frozen signal
                    panel.greenRoad = panel.pausedRoad;
                    panel.countdown = panel.pausedCountdown;
                    panel.signalState = panel.pausedState;

                    panel.emergencyMode = false;
                    continue;
                }

                // 🚦 Normal countdown (checks every second)
                panel.repaint();
                Thread.sleep(1000);

                if (!panel.emergencyMode) {
                    panel.countdown--;

                    if (panel.countdown <= 3)
                        panel.signalState = "YELLOW";
                    else
                        panel.signalState = "GREEN";

                    if (panel.countdown == 0) {
                        panel.countdown = 10;
                        panel.rotateSignal();
                    }
                }

            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
}  

class AnimationThread extends Thread {

    private final TrafficPanel panel;

    public AnimationThread(TrafficPanel panel) {
        this.panel = panel;
    }

    @Override
    public void run() {
        while (true) {
            try {
                panel.updateVehicles();
                panel.repaint();
                Thread.sleep(20);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
}