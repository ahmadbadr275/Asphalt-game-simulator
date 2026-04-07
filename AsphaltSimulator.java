import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.MediaType;

import java.util.HashMap;
import java.util.Map;

@SpringBootApplication
public class AsphaltSimulatorFinal {

    public static void main(String[] args) {
        SpringApplication.run(AsphaltSimulatorFinal.class, args);
    }

    // Car model with physics
    static class Car {
        private String name;
        private double x = 100, y = 100;
        private double speed = 0;
        private double maxSpeed;
        private double acceleration;
        private double friction = 0.95;
        private double nitro = 100;
        private double angle = 0;

        public Car(String name, double maxSpeed, double acceleration) {
            this.name = name;
            this.maxSpeed = maxSpeed;
            this.acceleration = acceleration;
        }

        public String getName() { return name; }
        public double getX() { return x; }
        public double getY() { return y; }
        public double getSpeed() { return speed; }
        public double getAngle() { return angle; }
        public double getNitro() { return nitro; }

        public void accelerate() { speed += acceleration; if(speed>maxSpeed) speed=maxSpeed; }
        public void brake() { speed *= 0.7; }
        public void useNitro() { if(nitro>=10) { speed += 20; nitro -= 10; if(speed>maxSpeed*1.2) speed=maxSpeed*1.2; } }
        public void turnLeft() { angle -= 5; }
        public void turnRight() { angle += 5; }

        public void move() {
            x += speed * Math.cos(Math.toRadians(angle));
            y += speed * Math.sin(Math.toRadians(angle));
            speed *= friction;
            if(x<0) x=0; if(y<0) y=0; if(x>780) x=780; if(y>580) y=580;
        }
    }

    // Controller
    @RestController
    @RequestMapping("/game")
    static class GameController {
        private Map<String, Car> cars = new HashMap<>();
        private Car activeCar;
        private String activeTrack = "Track 1";

        public GameController() {
            cars.put("Bugatti", new Car("Bugatti", 20, 2));
            cars.put("Ferrari", new Car("Ferrari", 18, 1.8));
            cars.put("Lamborghini", new Car("Lamborghini", 19, 1.9));
            cars.put("Porsche", new Car("Porsche", 17, 1.7));
            cars.put("McLaren", new Car("McLaren", 19, 1.9));
            cars.put("Koenigsegg", new Car("Koenigsegg", 21, 2.1));

            activeCar = cars.get("Bugatti");
        }

        @GetMapping("/cars")
        public Map<String, Car> getCars() { return cars; }

        @PostMapping("/selectCar")
        public String selectCar(@RequestParam String name) {
            if(cars.containsKey(name)) { activeCar = cars.get(name); return "Selected "+name; }
            return "Car not found";
        }

        @PostMapping("/selectTrack")
        public String selectTrack(@RequestParam String track) { activeTrack=track; return "Track "+track; }

        @GetMapping("/track")
        public String getTrack() { return activeTrack; }

        @GetMapping("/status")
        public Car status() { activeCar.move(); return activeCar; }

        @PostMapping("/accelerate") public Car accelerate() { activeCar.accelerate(); return activeCar; }
        @PostMapping("/brake") public Car brake() { activeCar.brake(); return activeCar; }
        @PostMapping("/nitro") public Car nitro() { activeCar.useNitro(); return activeCar; }
        @PostMapping("/left") public Car left() { activeCar.turnLeft(); return activeCar; }
        @PostMapping("/right") public Car right() { activeCar.turnRight(); return activeCar; }
    }

    // Frontend
    @Controller
    static class FrontendController {
        @GetMapping(value="/", produces = MediaType.TEXT_HTML_VALUE)
        @ResponseBody
        public String index() {
            return """
            <html>
            <body style="background:#111; color:white; text-align:center; font-family:sans-serif;">
            <h1>Mini Asphalt Simulator</h1>

            <p>Car: <span id="carName">Bugatti</span> | Speed: <span id="speed">0</span> km/h</p>
            <div id="nitroBar" style="width:200px;height:20px;background:#555;margin:auto;">
                <div id="nitroFill" style="width:200px;height:20px;background:yellow;"></div>
            </div>
            <p>Track: <span id="track">Track 1</span></p>

            <div>
                <button onclick="selectCar('Bugatti')">Bugatti</button>
                <button onclick="selectCar('Ferrari')">Ferrari</button>
                <button onclick="selectCar('Lamborghini')">Lamborghini</button>
                <button onclick="selectCar('Porsche')">Porsche</button>
                <button onclick="selectCar('McLaren')">McLaren</button>
                <button onclick="selectCar('Koenigsegg')">Koenigsegg</button>
            </div>
            <div>
                <button onclick="selectTrack('Track 1')">Track 1</button>
                <button onclick="selectTrack('Track 2')">Track 2</button>
                <button onclick="selectTrack('Track 3')">Track 3</button>
            </div>
            <div>
                <button onclick="accelerate()">Accelerate</button>
                <button onclick="brake()">Brake</button>
                <button onclick="nitro()">Nitro</button>
                <button onclick="left()">Left</button>
                <button onclick="right()">Right</button>
            </div>

            <canvas id="trackCanvas" width="800" height="600" style="background:#333; display:block; margin:auto; border:2px solid #555;"></canvas>

            <script>
            const canvas=document.getElementById('trackCanvas');
            const ctx=canvas.getContext('2d');

            function update(){
                fetch('/game/status').then(r=>r.json()).then(d=>{
                    document.getElementById('carName').innerText=d.name;
                    document.getElementById('speed').innerText=Math.round(d.speed);
                    document.getElementById('nitroFill').style.width=d.nitro*10+'px';

                    ctx.clearRect(0,0,800,600);
                    // Track
                    ctx.fillStyle='#555';
                    ctx.fillRect(50,50,700,500);
                    // Car
                    ctx.save();
                    ctx.translate(d.x,d.y);
                    ctx.rotate(d.angle*Math.PI/180);
                    ctx.fillStyle='red';
                    ctx.fillRect(-15,-10,30,20);
                    ctx.restore();
                });
                fetch('/game/track').then(r=>r.text()).then(track=>document.getElementById('track').innerText=track);
            }

            function selectCar(name){ fetch('/game/selectCar?name='+name,{method:'POST'}).then(update); }
            function selectTrack(track){ fetch('/game/selectTrack?track='+track,{method:'POST'}).then(update); }
            function accelerate(){ fetch('/game/accelerate',{method:'POST'}).then(update); }
            function brake(){ fetch('/game/brake',{method:'POST'}).then(update); }
            function nitro(){ fetch('/game/nitro',{method:'POST'}).then(update); }
            function left(){ fetch('/game/left',{method:'POST'}).then(update); }
            function right(){ fetch('/game/right',{method:'POST'}).then(update); }

            setInterval(update,50);
            </script>
            </body>
            </html>
            """;
        }
    }
}
