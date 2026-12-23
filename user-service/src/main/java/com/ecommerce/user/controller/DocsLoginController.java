package com.ecommerce.user.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DocsLoginController {

	@GetMapping("/Users/login")
	public String loginPage() {
		return "forward:/Users/login.html";
	}
}
