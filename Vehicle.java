package trafficsystem;

public class Vehicle implements Comparable<Vehicle> {

    private String type;
    private int priority;

    public Vehicle(String type, int priority) {
        this.type = type;
        this.priority = priority;
    }

    public String getType() {
        return type;
    }

    public int getPriority() {
        return priority;
    }

    @Override
    public int compareTo(Vehicle other) {
        return Integer.compare(this.priority, other.priority);
    }

    @Override
    public String toString() {
        return type;
    }
}