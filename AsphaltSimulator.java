import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

@SpringBootApplication
public class AsphaltSimulator {

    public static void main(String[] args) {
        SpringApplication.run(AsphaltSimulator.class, args);
    }

    // Simple Car model
    static class Car {
        private double speed = 0;
        private double maxSpeed = 350;
        private double acceleration = 10;
        private double nitro = 100;

        public double getSpeed() { return speed; }
        public double getNitro() { return nitro; }

        public void accelerate() { if (speed < maxSpeed) speed += acceleration; }
        public void brake() { if (speed > 0) speed -= acceleration; }
        public void useNitro() {
            if (nitro > 0) {
                speed += 20;
                nitro -= 10;
                if (speed > maxSpeed) speed = maxSpeed;
            }
        }
    }

    // REST Controller for car actions
    @RestController
    @RequestMapping("/game")
    static class GameController {
        private Car car = new Car();

        @GetMapping("/status")
        public Car status() { return car; }

        @PostMapping("/accelerate")
        public Car accelerate() { car.accelerate(); return car; }

        @PostMapping("/brake")
        public Car brake() { car.brake(); return car; }

        @PostMapping("/nitro")
        public Car nitro() { car.useNitro(); return car; }
    }

    // Serve frontend from a simple HTML string
    @Controller
    static class FrontendController {
        @GetMapping(value = "/", produces = MediaType.TEXT_HTML_VALUE)
        @ResponseBody
        public String index() {
            return """
                <!DOCTYPE html>
                <html>
                <head>
                    <title>Asphalt Simulator</title>
                </head>
                <body>
                <h1>🏎️ Asphalt Simulator</h1>
                <p>Speed: <span id="speed">0</span> km/h</p>
                <p>Nitro: <span id="nitro">100</span></p>
                <button onclick="accelerate()">Accelerate</button>
                <button onclick="brake()">Brake</button>
                <button onclick="nitro()">Nitro</button>

                <script>
                function update() {
                    fetch('/game/status')
                    .then(res => res.json())
                    .then(data => {
                        document.getElementById("speed").innerText = data.speed.toFixed(0);
                        document.getElementById("nitro").innerText = data.nitro.toFixed(0);
                    });
                }

                function accelerate() {
                    fetch('/game/accelerate', { method: 'POST' }).then(update);
                }

                function brake() {
                    fetch('/game/brake', { method: 'POST' }).then(update);
                }

                function nitro() {
                    fetch('/game/nitro', { method: 'POST' }).then(update);
                }

                setInterval(update, 500);
                </script>
                </body>
                </html>
            """;
        }
    }
}
