import java.nio.file.*;

public class FixTests {
    public static void main(String[] args) throws Exception {
        Path p = Paths.get("src/test/java/com/team/pokemontcg/engine/trainer/TrainerCardEffectTests.java");
        String s = new String(Files.readAllBytes(p));
        s = s.replace("handler.apply(playerState", "handler.apply(board, playerState");
        Files.write(p, s.getBytes());
    }
}
