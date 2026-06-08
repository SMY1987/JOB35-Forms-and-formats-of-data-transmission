package JOB35Formsandformatsofdatatransmission;

public class Main {
    public static void main(String[] args) {
        int port = 9999;

        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.err.println("Неверный номер порта. Используется порт по умолчанию: " + port);
            }
        }

        Server server = new Server(port);
        server.start();
    }
}