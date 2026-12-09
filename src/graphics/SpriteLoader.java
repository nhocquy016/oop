package graphics;

import java.awt.image.BufferedImage;
import java.io.IOException;
import javax.imageio.ImageIO;

public class SpriteLoader {

    public static BufferedImage load(String path) {
        try {
            return ImageIO.read(
                SpriteLoader.class.getResource(path)
            );
        } catch (IOException | IllegalArgumentException e) {
            throw new RuntimeException(
                "Could not load sprite: " + path, e
            );
        }
    }
}
