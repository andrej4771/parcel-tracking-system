package mk.ukim.finki.eurekaserver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;
//ja importirame potrebnata anotacija 

@SpringBootApplication
@EnableEurekaServer // se aktivira funkcionalnosta na eureka server vo spring boot
public class EurekaServerApplication {

	public static void main(String[] args) {
		SpringApplication.run(EurekaServerApplication.class, args);
	}

}
