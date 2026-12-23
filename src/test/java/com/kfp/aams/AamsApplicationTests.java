package com.kfp.aams;

import com.kfp.aams.menu.service.MenuService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class AamsApplicationTests {

	@Autowired
	private MenuService menuService;

	@Test
	void contextLoads() {
		assertThat(menuService).isNotNull();
	}
}
