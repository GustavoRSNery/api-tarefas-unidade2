package tasks.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** OpenAPI metadata shown at the top of Swagger UI (/docs). */
@Configuration
public class OpenApiConfig {

	@Bean
	OpenAPI tasksOpenApi() {
		return new OpenAPI().info(new Info()
				.title("API de Tarefas Pessoais")
				.version("1.0.0")
				.description("""
						API RESTful para criar, listar, atualizar e excluir tarefas pessoais.
						Todo erro segue o formato ErrorResponse (status, error, message, path e, em validacao, fields).
						Referencia completa: docs/API.md no repositorio."""));
	}
}
