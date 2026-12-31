package snippet;

public class Snippet {
	server:
	  port: 8080
	
	spring:
	  application:
	    name: pocket-fatoora
	  datasource:
	    url: jdbc:postgresql://localhost:5432/pocket_fatoora?useSSL=false&serverTimezone=Asia/Riyadh
	    username: postgres
	    password: test
	    driver-class-name: org.postgresql.Driver
	    hikari:
	      maximum-pool-size: 10
	      minimum-idle: 2
	      idle-timeout: 30000
	      connection-timeout: 20000
	  jpa:
	    database-platform: org.hibernate.dialect.PostgreSQL10Dialect
	    hibernate:
	      ddl-auto: update
	    show-sql: true
	    properties:
	      hibernate:
	        format_sql: true
	        jdbc:
	          time_zone: Asia/Riyadh
	          lob:
	            non_contextual_creation: true
	  jackson:
	    time-zone: Asia/Riyadh
	    serialization:
	      write-dates-as-timestamps: false
	
	zatca:
	  environment: sandbox
	  base-url: https://zatca.gov.sa
	
	logging:
	  level:
	    root: INFO
	    com.pocketfatoora: DEBUG
	    org.springframework.web.client.RestTemplate: DEBUG
	
}

