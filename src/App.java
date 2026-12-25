import TourSystem.Presentation.WebAppServer;
import java.util.Arrays;

public class App {
    public static void main(String[] args) throws Exception {
        String[] webArgs = args.length > 0 && "--web".equalsIgnoreCase(args[0])
                ? Arrays.copyOfRange(args, 1, args.length)
                : args;
        WebAppServer.main(webArgs);
    }
}
