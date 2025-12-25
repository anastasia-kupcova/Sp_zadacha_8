public class Test {
    private String userName;
    private int userAge;

    public void printUserInfo() {
        System.out.println("Name: " + userName);
        System.out.println("Age: " + userAge);
    }

    public static void main(String[] args) {
        Test test = new Test();
        test.printUserInfo();
    }
}