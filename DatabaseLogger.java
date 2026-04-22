package trafficsystem;

import java.sql.Connection;
import java.sql.PreparedStatement;

public class DatabaseLogger {

    public static void save(String msg) {
        try {
            System.out.println("Trying to save: " + msg);

            Connection con = DBUtil.getConnection();

            if (con == null) {
                System.out.println("Connection is NULL");
                return;
            }

            System.out.println("Connected Successfully");

            String sql = "INSERT INTO traffic_logs(message) VALUES(?)";
            PreparedStatement ps = con.prepareStatement(sql);
            ps.setString(1, msg);

            int rows = ps.executeUpdate();
            System.out.println("Inserted rows: " + rows);

            con.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}