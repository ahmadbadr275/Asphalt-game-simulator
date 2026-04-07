import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.MediaType;

import java.util.*;

@SpringBootApplication
public class Asphalt3DFull {

    public static void main(String[] args) {
        SpringApplication.run(Asphalt3DFull.class, args);
    }

    // ---------------------------------------
    // Car class with physics
    static class Car {
        private String name;
        private double x=0, z=0;
        private double speed=0;
        private double angle=0;
        private double maxSpeed;
        private double acceleration;
        private double friction=0.95;
        private double nitro=100;
        private boolean isAI=false;
        private List<double[]> aiPath=null;
        private int pathIndex=0;

        public Car(String name,double maxSpeed,double acceleration){
            this.name=name; this.maxSpeed=maxSpeed; this.acceleration=acceleration;
        }

        public Car(String name,double maxSpeed,double acceleration, List<double[]> aiPath){
            this(name,maxSpeed,acceleration);
            this.isAI=true;
            this.aiPath=aiPath;
        }

        public String getName(){return name;}
        public double getX(){return x;}
        public double getZ(){return z;}
        public double getSpeed(){return speed;}
        public double getAngle(){return angle;}
        public double getNitro(){return nitro;}
        public boolean isAI(){return isAI;}

        // Player controls
        public void accelerate(){ speed+=acceleration; if(speed>maxSpeed) speed=maxSpeed; }
        public void brake(){ speed*=0.7; }
        public void useNitro(){ if(nitro>=10){ speed+=20; nitro-=10; if(speed>maxSpeed*1.2) speed=maxSpeed*1.2; } }
        public void left(){ angle-=5; }
        public void right(){ angle+=5; }

        // Move function
        public void move(){
            if(isAI && aiPath!=null && aiPath.size()>0){
                followPath();
            } else {
                x += speed*Math.sin(Math.toRadians(angle));
                z += speed*Math.cos(Math.toRadians(angle));
                speed*=friction;
            }
            // Keep within track bounds
            if(x<-25) x=-25; if(x>25) x=25;
            if(z<-25) z=-25; if(z>25) z=25;
        }

        private void followPath(){
            double[] target = aiPath.get(pathIndex);
            double dx = target[0]-x;
            double dz = target[1]-z;
            double targetAngle = Math.toDegrees(Math.atan2(dx,dz));
            double angleDiff = targetAngle-angle;
            if(angleDiff>180) angleDiff-=360;
            if(angleDiff<-180) angleDiff+=360;
            if(angleDiff>2) angle+=2;
            else if(angleDiff<-2) angle-=2;
            speed+=acceleration*0.5;
            if(speed>maxSpeed) speed=maxSpeed;
            x += speed*Math.sin(Math.toRadians(angle));
            z += speed*Math.cos(Math.toRadians(angle));
            speed*=friction;

            // check if close to target
            if(Math.hypot(dx,dz)<1){
                pathIndex=(pathIndex+1)%aiPath.size();
            }
        }
    }

    // ---------------------------------------
    // Controller
    @RestController
    @RequestMapping("/game")
    static class GameController {
        private Map<String, Car> cars = new LinkedHashMap<>();
        private Car activeCar;
        private String activeTrack="Track 1";
        private Map<String,List<double[]>> tracks = new HashMap<>();

        public GameController(){
            // Tracks (paths for AI cars)
            tracks.put("Track 1", Arrays.asList(
                new double[]{-20,-20}, new double[]{20,-20}, new double[]{20,20}, new double[]{-20,20}
            ));
            tracks.put("Track 2", Arrays.asList(
                new double[]{-15,-15}, new double[]{15,-15}, new double[]{15,15}, new double[]{-15,15}
            ));
            tracks.put("Track 3", Arrays.asList(
                new double[]{-25,0}, new double[]{0,25}, new double[]{25,0}, new double[]{0,-25}
            ));

            // Player cars
            cars.put("Bugatti", new Car("Bugatti",2,0.2));
            cars.put("Ferrari", new Car("Ferrari",1.8,0.18));
            cars.put("Lamborghini", new Car("Lamborghini",1.9,0.19));
            cars.put("Porsche", new Car("Porsche",1.7,0.17));
            cars.put("McLaren", new Car("McLaren",1.9,0.19));
            cars.put("Koenigsegg", new Car("Koenigsegg",2.1,0.21));

            // AI cars
            cars.put("AI_Bugatti", new Car("AI_Bugatti",1.8,0.18,tracks.get("Track 1")));
            cars.put("AI_Ferrari", new Car("AI_Ferrari",1.7,0.17,tracks.get("Track 1")));
            cars.put("AI_Lambo", new Car("AI_Lambo",1.9,0.19,tracks.get("Track 1")));

            activeCar = cars.get("Bugatti");
        }

        @GetMapping("/cars") public Map<String,Car> getCars(){return cars;}
        @PostMapping("/selectCar") public String selectCar(@RequestParam String name){
            if(cars.containsKey(name)){activeCar=cars.get(name);return "Selected "+name;}
            return "Car not found";
        }
        @PostMapping("/selectTrack") public String selectTrack(@RequestParam String track){ activeTrack=track; return "Selected "+track; }
        @GetMapping("/track") public String getTrack(){ return activeTrack; }

        @GetMapping("/status"){ 
            cars.values().forEach(Car::move);
            return activeCar; 
        }
        @PostMapping("/accelerate"){ activeCar.accelerate(); return activeCar;}
        @PostMapping("/brake"){ activeCar.brake(); return activeCar;}
        @PostMapping("/nitro"){ activeCar.useNitro(); return activeCar;}
        @PostMapping("/left"){ activeCar.left(); return activeCar;}
        @PostMapping("/right"){ activeCar.right(); return activeCar;}
    }

    // ---------------------------------------
    // Frontend controller will come next
    @Controller
    static class FrontendController{
        @GetMapping(value="/",produces=MediaType.TEXT_HTML_VALUE)
        @ResponseBody
        public String index(){
            return """
            <!DOCTYPE html>
            <html>
            <head><title>Mini Asphalt 3D Full</title>
            <style>body{margin:0;} canvas{display:block;}</style>
            </head>
            <body>
            <div style="position:absolute;top:10px;left:10px;z-index:10;color:white;">
                <span>Car: <span id="carName">Bugatti</span></span> | 
                <span>Nitro: <span id="nitro">100</span></span><br>
                <button onclick="send('accelerate')">Accelerate</button>
                <button onclick="send('brake')">Brake</button>
                <button onclick="send('nitro')">Nitro</button>
                <button onclick="send('left')">Left</button>
                <button onclick="send('right')">Right</button>
            </div>
            <script src="https://cdnjs.cloudflare.com/ajax/libs/three.js/r152/three.min.js"></script>
            <script>
            let scene = new THREE.Scene();
            scene.background = new THREE.Color(0x111111);
            let camera = new THREE.PerspectiveCamera(75,window.innerWidth/window.innerHeight,0.1,1000);
            let renderer = new THREE.WebGLRenderer();
            renderer.setSize(window.innerWidth,window.innerHeight);
            document.body.appendChild(renderer.domElement);

            // Track
            let trackGeo = new THREE.PlaneGeometry(50,50);
            let trackMat = new THREE.MeshBasicMaterial({color:0x444444});
            let track = new THREE.Mesh(trackGeo,trackMat);
            track.rotation.x=-Math.PI/2;
            scene.add(track);

            // Cars
            let carObjs = {};
            fetch('/game/cars').then(r=>r.json()).then(data=>{
                for(let key in data){
                    let boxGeo = new THREE.BoxGeometry(1,0.5,2);
                    let color = key.includes('AI')?0x00ff00:0xff0000;
                    let boxMat = new THREE.MeshBasicMaterial({color:color});
                    let carMesh = new THREE.Mesh(boxGeo,boxMat);
                    scene.add(carMesh);
                    carObjs[key]=carMesh;
                }
            });

            function updateCars(){
                fetch('/game/status').then(r=>r.json()).then(d=>{
                    document.getElementById('carName').innerText=d.name;
                    document.getElementById('nitro').innerText=Math.round(d.nitro);
                });
                fetch('/game/cars').then(r=>r.json()).then(data=>{
                    for(let key in data){
                        let c = data[key];
                        if(carObjs[key]){
                            carObjs[key].position.set(c.x,0.25,c.z);
                            carObjs[key].rotation.y = -c.angle*Math.PI/180;
                        }
                    }
                });
            }

            function send(action){
                fetch('/game/'+action,{method:'POST'}).then(updateCars);
            }

            camera.position.set(0,5,10);
            camera.lookAt(0,0,0);

            function animate(){ requestAnimationFrame(animate); updateCars(); 
                // camera follows player car
                if(carObjs['Bugatti']){
                    let p = carObjs['Bugatti'].position;
                    camera.position.set(p.x,5,p.z+10);
                    camera.lookAt(p);
                }
                renderer.render(scene,camera);
            }
            animate();
            </script>
            </body>
            </html>
            """;
        }
    }
}
