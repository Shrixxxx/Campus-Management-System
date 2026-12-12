import java.sql.*;
import java.util.Scanner;
import java.util.ArrayList;
import java.util.List;

// ==========================================
// 1. THE MODEL (Data Object)
// ==========================================
class Student {
    private int sno;
    private String regId;
    private String name;
    private String phone;
    private String department;
    private String bloodGroup;

    public Student(int sno, String regId, String name, String phone, String department, String bloodGroup) {
        this.sno = sno;
        this.regId = regId;
        this.name = name;
        this.phone = phone;
        this.department = department;
        this.bloodGroup = bloodGroup;
    }

    public Student(String regId, String name, String phone, String department, String bloodGroup) {
        this.regId = regId;
        this.name = name;
        this.phone = phone;
        this.department = department;
        this.bloodGroup = bloodGroup;
    }

    public int getSno() { return sno; }
    public String getRegId() { return regId; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public String getDepartment() { return department; }
    public String getBloodGroup() { return bloodGroup; }
}

// ==========================================
// 2. THE VIEW (User Interface/Console Outputs)
// ==========================================
class StudentView {
    public void displayProfile(Student s) {
        System.out.println("S.No: " + s.getSno() + " | Reg ID: " + s.getRegId() + 
                           " | Name: " + s.getName() + " | Phone: " + s.getPhone() + 
                           " | Dept: " + s.getDepartment() + " | Blood: " + s.getBloodGroup());
    }

    public void displayProfileHeader() {
        System.out.println("\n==========================================================================================");
        System.out.println("                                ALL REGISTERED STUDENT PROFILES                           ");
        System.out.println("==========================================================================================");
    }

    public void displayProfileFooter() {
        System.out.println("==========================================================================================");
    }
    
    public void displayMessage(String msg) {
        System.out.println(msg);
    }
}

// ==========================================
// 3. THE DATA ACCESS OBJECT (MySQL Connection)
// ==========================================
class StudentDAO {
    private static final String ENGINE_URL = "jdbc:mysql://localhost:3306/";
    private static final String TARGET_DB_URL = "jdbc:mysql://localhost:3306/campus_db";
    private static final String USER = "root";
    private static final String PASSWORD = "YOUR_MYSQL_PASSWORD";


    public StudentDAO() {
        initializeStorage();
    }

    private void initializeStorage() {
        try (Connection conn = DriverManager.getConnection(ENGINE_URL, USER, PASSWORD);
             Statement stmt = conn.createStatement()) {
            
            stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS campus_db");
            stmt.executeUpdate("USE campus_db");
            
            String tableTemplate = "CREATE TABLE IF NOT EXISTS student_profiles (" +
                                   "sno INT AUTO_INCREMENT UNIQUE, " +
                                   "reg_id VARCHAR(50) PRIMARY KEY, " +
                                   "name VARCHAR(100) NOT NULL, " +
                                   "phone VARCHAR(15) NOT NULL, " +
                                   "department VARCHAR(50) NOT NULL, " +
                                   "blood_group VARCHAR(5) NOT NULL" +
                                   ")";
            stmt.executeUpdate(tableTemplate);
            
        } catch (SQLException e) {
            System.err.println("Storage setup failed: " + e.getMessage());
        }
    }

    private Connection getActiveConnection() throws SQLException {
        return DriverManager.getConnection(TARGET_DB_URL, USER, PASSWORD);
    }

    public boolean saveRecord(Student s) {
        String query = "INSERT INTO student_profiles (reg_id, name, phone, department, blood_group) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = getActiveConnection(); 
             PreparedStatement pstmt = conn.prepareStatement(query)) {
             
            pstmt.setString(1, s.getRegId());
            pstmt.setString(2, s.getName());
            pstmt.setString(3, s.getPhone());
            pstmt.setString(4, s.getDepartment());
            pstmt.setString(5, s.getBloodGroup());
            
            return pstmt.executeUpdate() > 0;
            
        } catch (SQLException e) {
            System.err.println("Write operation error: " + e.getMessage());
            return false;
        }
    }

    public Student fetchRecord(String targetRegId) {
        String query = "SELECT * FROM student_profiles WHERE reg_id = ?";
        try (Connection conn = getActiveConnection(); 
             PreparedStatement pstmt = conn.prepareStatement(query)) {
             
            pstmt.setString(1, targetRegId);
            ResultSet results = pstmt.executeQuery();
            
            if (results.next()) {
                return new Student(
                    results.getInt("sno"),
                    results.getString("reg_id"),
                    results.getString("name"),
                    results.getString("phone"),
                    results.getString("department"),
                    results.getString("blood_group")
                );
            }
            
        } catch (SQLException e) {
            System.err.println("Read operation error: " + e.getMessage());
        }
        return null;
    }

    public List<Student> fetchAllRecords() {
        List<Student> list = new ArrayList<>();
        String query = "SELECT * FROM student_profiles ORDER BY sno ASC";
        try (Connection conn = getActiveConnection();
             Statement stmt = conn.createStatement();
             ResultSet results = stmt.executeQuery(query)) {
             
            while (results.next()) {
                list.add(new Student(
                    results.getInt("sno"),
                    results.getString("reg_id"),
                    results.getString("name"),
                    results.getString("phone"),
                    results.getString("department"),
                    results.getString("blood_group")
                ));
            }
        } catch (SQLException e) {
            System.err.println("Bulk read operation error: " + e.getMessage());
        }
        return list;
    }
}

// ==========================================
// 4. THE CONTROLLER (The Logic Bridge)
// ==========================================
class StudentController {
    private StudentDAO databaseAgent;
    private StudentView interfaceAgent;

    public StudentController(StudentDAO databaseAgent, StudentView interfaceAgent) {
        this.databaseAgent = databaseAgent;
        this.interfaceAgent = interfaceAgent;
    }

    public void processRegistration(String regId, String name, String phone, String department, String bloodGroup) {
        Student freshStudent = new Student(regId, name, phone, department, bloodGroup);
        if (databaseAgent.saveRecord(freshStudent)) {
            interfaceAgent.displayMessage("\n[SUCCESS] Profile committed to storage system for: " + name);
        } else {
            interfaceAgent.displayMessage("\n[FAIL] Submission aborted. Registration ID might be a duplicate.");
        }
    }

    public void processSearch(String regId) {
        Student foundData = databaseAgent.fetchRecord(regId);
        if (foundData != null) {
            interfaceAgent.displayProfileHeader();
            interfaceAgent.displayProfile(foundData);
            interfaceAgent.displayProfileFooter();
        } else {
            interfaceAgent.displayMessage("\n[NOT FOUND] No record tracking under ID: " + regId);
        }
    }

    public void processDisplayAll() {
        List<Student> students = databaseAgent.fetchAllRecords();
        if (students.isEmpty()) {
            interfaceAgent.displayMessage("\n[INFO] The database registry is currently empty.");
        } else {
            interfaceAgent.displayProfileHeader();
            for (Student s : students) {
                interfaceAgent.displayProfile(s);
            }
            interfaceAgent.displayProfileFooter();
        }
    }
}

// ==========================================
// 5. MAIN RUNNER (Entry Point & Menu)
// ==========================================
public class CampusRegistry {
    public static void main(String[] args) {
        StudentDAO dbAgent = new StudentDAO();
        StudentView viewAgent = new StudentView();
        StudentController controllerAgent = new StudentController(dbAgent, viewAgent);
        Scanner inputScanner = new Scanner(System.in);

        while (true) {
            System.out.println("\n--- CAMPUS MANAGEMENT SYSTEM MENU ---");
            System.out.println("1. Register a Brand New Student Profile");
            System.out.println("2. Query a Student Profile via Unique Reg ID");
            System.out.println("3. Display All Student Records");
            System.out.println("4. Terminate Runtime Execution Loop");
            System.out.print("Enter selection choice sequence (1-4): ");
            
            String userInput = inputScanner.nextLine().trim();

            if (userInput.equals("1")) {
                System.out.println("\n[DATA INPUT CONFIGURATION MODE]");
                System.out.print("Assign Registration ID: ");
                String regId = inputScanner.nextLine().trim();
                
                System.out.print("Provide Full Name: ");
                String name = inputScanner.nextLine().trim();
                                System.out.print("Provide Phone Contact Number: ");
                String phone = inputScanner.nextLine().trim();
                
                System.out.print("Provide Academic Department: ");
                String dept = inputScanner.nextLine().trim();
                
                System.out.print("Provide Medical Blood Group Status: ");
                String blood = inputScanner.nextLine().trim();

                controllerAgent.processRegistration(regId, name, phone, dept, blood);
            } 
            else if (userInput.equals("2")) {
                System.out.print("\nEnter targeted Unique Registration ID string: ");
                String queryId = inputScanner.nextLine().trim();
                controllerAgent.processSearch(queryId);
            } 
            else if (userInput.equals("3")) {
                controllerAgent.processDisplayAll();
            } 
            else if (userInput.equals("4")) {
                System.out.println("\nSafely closing core execution threads. Application shut down successfully.");
                break;
            } 
            else {
                System.out.println("\n[ERROR ALERT] Command string unrecognized. Enter digits 1 to 4 exclusively.");
            }
        }
        inputScanner.close();
    }
}

