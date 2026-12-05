package com.tucasaca.tienda;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// Override del datasource a H2 en memoria: así el test de contexto corre sin
// un MySQL local levantado (antes fallaba al no poder conectar a la DB real).
@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:context-test;DB_CLOSE_DELAY=-1",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop"
})
class TiendaApplicationTests {

	@Test
	void contextLoads() {
	}

}
