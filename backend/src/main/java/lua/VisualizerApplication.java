package lua;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Servidor HTTP del visualizador. El intérprete vive en lua.interp; los endpoints en lua.web. */
@SpringBootApplication
public class VisualizerApplication {
    public static void main(String[] args) {
        SpringApplication.run(VisualizerApplication.class, args);
    }
}
