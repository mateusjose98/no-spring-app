# Guia de contribuicao — No Spring App

## Proposito e restricao principal

Este repositorio e um backend ERP destinado a producao, organizado como monolito modular e arquitetura hexagonal. A proposta e usar composicao explicita e bibliotecas leves em Java 21, **sem Spring**.

Nao adicione Spring Boot, Spring Framework, Spring Data, Spring MVC, Spring DI ou anotacoes do ecossistema Spring. Nao recrie uma camada de framework. Dependencias, configuracao, criacao de objetos, rotas, banco e ciclo de vida sao ligados explicitamente pelo codigo.

Stack atual: Maven, Java 21, Javalin 7, Jackson, HikariCP, Jdbi, Flyway, H2, SLF4J Simple, JUnit 5 e Mockito.

## Comandos essenciais

```powershell
# Compilar e executar a suite
mvn test

# Subir a aplicacao localmente
mvn clean compile exec:java

# Gerar o JAR executavel (inclui dependencias)
mvn clean package
```

Os testes usam `src/test/resources/application.properties`, que aponta para H2 em memoria. A aplicacao local usa H2 em arquivo em `./data/vacation`, uma escolha atual para manter o projeto executavel localmente; o banco podera ser substituido no futuro sem alterar a arquitetura. O `Dockerfile` constroi um JAR sombreado e executa-o como usuario nao privilegiado.

## Estrutura

```text
src/main/java/com/playground/vacation/
├── Main.java                         # Composition root e shutdown hook
├── bootstrap/                        # Configuracao manual de HTTP, banco, rotas e properties
├── shared/                           # Contratos tecnicos e de dominio reutilizaveis
│   ├── adapter/in/http/              # ApiResponse, logging e handlers globais
│   ├── application/result/           # UseCaseResult e ResultType
│   └── domain/validation/            # ValidationError e ValidationNotification
└── core/
    └── <modulo>/                     # users, supplier, products, inventory
        ├── domain/model/             # Modelo e comportamento de dominio
        ├── domain/validation/        # Regras de validacao do modulo
        ├── application/port/in/      # Casos de uso, inputs e outputs
        ├── application/port/out/     # Dependencias requeridas pela aplicacao
        ├── application/service/      # Implementacoes dos casos de uso
        └── adapter/
            ├── in/                  # Controller, Routes e dto HTTP
            └── out/                 # Adaptadores Jdbi

src/main/resources/
├── application.properties            # Configuracao filtrada pelo Maven
└── db/migration/V<numero>__<nome>.sql

src/test/java/
├── bootstrap/                        # Testes de infraestrutura de bootstrap
├── core/                             # Testes unitarios de dominio e servicos
└── integration/                      # HTTP + Jdbi + H2 + Flyway
```

Os nomes dos modulos existentes devem ser preservados ao trabalhar neles (`users`, `supplier`, `products`, `inventory`), mesmo que haja variacoes historicas de singular/plural em caminhos de teste. Para um novo modulo, escolha um nome em ingles e mantenha-o igual em todo o caminho, package, rota e migration.

## Arquitetura e direcao das dependencias

Cada modulo possui seu dominio e seus casos de uso. A direcao permitida e:

```text
HTTP (Routes -> Controller -> DTO) -> port/in -> service -> port/out -> adapter/out (Jdbi)
                                      |              |
                                      +-> domain <---+
```

- `domain` nao depende de HTTP, Javalin, Jdbi, SQL ou configuracao.
- `application/service` implementa uma interface em `port/in`, recebe dependencias apenas por construtor e conhece persistencia por interfaces em `port/out`.
- `adapter/in` converte a requisicao em input, chama o caso de uso e converte `UseCaseResult` em HTTP/JSON; nao contem regra de negocio nem SQL.
- `adapter/out` implementa ports com Jdbi e restaura objetos de dominio a partir de linhas SQL.
- `Main` e o unico composition root: instancia repositories, unit of work, services e controllers com `new`, e os entrega a `JavalinFactory`.
- `bootstrap` centraliza o carregamento de properties, pool Hikari, Flyway, Jdbi, Javalin, CORS, JSON, rotas globais e shutdown.

Ao criar um recurso HTTP, crie o DTO de request como `record`, um `Controller` fino e uma classe `XxxRoutes` com `register(RoutesConfig, XxxController)`. Registre o modulo em `Routes`, e injete suas dependencias em `Main` e em `JavalinFactory` explicitamente.

## Dominio, validacao e resultados

- Os modelos atuais sao classes `final`, imutaveis, com campos `final`, construtor privado e acessores no estilo `id()`; mantenha esse padrao.
- Criacao: use fabrica estatica `create(...)` que normaliza os dados, acumula erros em `ValidationNotification` e retorna `Optional.empty()` se houver falha. Gere `UUID` e `Instant.now().truncatedTo(ChronoUnit.MICROS)` no dominio quando apropriado.
- Restauracao de persistencia: use uma fabrica `restore(...)`; nao encaminhe estado de banco diretamente para construtor publico.
- Normalizar antes de validar: `trim`, colapsar espacos quando fizer sentido, e-mail em minusculas (idealmente `Locale.ROOT`), documento apenas com digitos, SKU em maiusculas. Preserve a semantica do campo.
- Validadores sao classes utilitarias `final`, com construtor privado e metodos estaticos. Acumule todas as falhas possiveis na ordem das regras, usando `ValidationError.field` ou `ValidationError.global`.
- Codigos de erro sao estaveis, em ingles, em `SCREAMING_SNAKE_CASE` e prefixados pelo contexto, por exemplo `PRODUCT_SKU_REQUIRED` e `INVENTORY_PRODUCT_NOT_FOUND`. O `field` deve corresponder ao campo JSON em camelCase.
- Uma regra de negocio que resulte em erro esperado retorna `UseCaseResult`: `validationFailure`, `conflict` ou `notFound`; nao lance excecao para esse fluxo.
- Use excecoes para violacoes tecnicas/invariantes impossiveis, protegendo argumentos obrigatorios com `Objects.requireNonNull(..., "<Dependency> is required")`.
- Inputs e outputs de caso de uso sao `record`s dentro de `port/in`. Outputs possuem `from(Model)` e nao expoem a entidade diretamente.

Para uma operacao que altere mais de uma tabela e precise de atomicidade, modele um port de unidade de trabalho/transacao em `application/port/out`, como `InventoryUnitOfWork`. Seu adaptador Jdbi deve executar tudo no mesmo `Handle`, por `jdbi.inTransaction(...)`; use bloqueio explicito (`FOR UPDATE`) quando a consistencia concorrente exigir.

## HTTP e API

- Rotas usam caminhos REST em plural, por exemplo `POST /users`, `POST /suppliers`, `POST /products` e `POST /inventory/entries`.
- Use `ApiResponse.success(data)` e `ApiResponse.failure(errors)` em toda resposta de negocio. O formato e `{ success, data, errors }`.
- Mapeie `ResultType`: `SUCCESS` -> 200 (ou 201 em criacao), `VALIDATION_ERROR` -> 422, `CONFLICT` -> 409 e `NOT_FOUND` -> 404.
- Erros de corpo JSON, requisicao malformada, rota inexistente e erros inesperados sao tratados em `GlobalExceptionHandler`; preserve esse ponto unico de tratamento e logging.
- Registre novas rotas no agregador `bootstrap/Routes`. Preserve `/health`, que expõe status, nome, versao e timestamp.
- Configure Jackson na `JavalinFactory`; datas devem continuar serializadas como ISO-8601, nao timestamps numericos.

## Persistencia e configuracao

- O SQL fica somente em adaptadores Jdbi e em migrations Flyway; use text blocks Java para consultas e binds nomeados (`:id`, `:createdAt`).
- Repositories implementam a interface local de `port/out`, usam `Jdbi` injetado no construtor e retornam `Optional<T>` em buscas que podem nao encontrar dados.
- Cada adaptador mapeia a linha para o modelo com `RowMapper` privado e chama `restore(...)`. Converta timestamps `OffsetDateTime` para `Instant`.
- Para escritas que esperam uma unica linha, valide o numero de linhas afetadas quando isso protege uma invariante.
- Toda alteracao de schema exige uma nova migration imutavel em `src/main/resources/db/migration`, no formato `V<proxima-versao>__<descricao_em_snake_case>.sql`. Nunca edite migration ja aplicada.
- Replique invariantes relevantes no banco: `NOT NULL`, `UNIQUE`, chaves estrangeiras, `CHECK` e indices. Colunas SQL ficam em `snake_case`; Java e JSON ficam em `camelCase`.
- Propriedades pertencem a `application.properties` e devem ser lidas por `ApplicationProperties`, sem bibliotecas de configuracao/injecao. Mantenha o filtro Maven para `application.name` e `application.version`.

## Estilo Java e nomenclatura

- Package base: `com.playground.vacation`; nomes de packages em minusculas, classes/interfaces em PascalCase, membros em camelCase e constantes em `UPPER_SNAKE_CASE`.
- Interfaces de entrada terminam em `UseCase`; implementacoes terminam em `Service`; interfaces de banco terminam em `Repository`; adaptadores Jdbi em `JdbiXxxRepository` ou `JdbiXxxUnitOfWork`.
- Prefira `final` em classes concretas, variaveis locais com `var` quando o tipo continuar claro, `record` para DTOs/configuracoes imutaveis e `Optional` somente como retorno de ausencia.
- Use `Objects.requireNonNull` nas dependencias de construtor e em argumentos internos indispensaveis, com mensagem explicativa em ingles.
- Formate chamadas longas em multiplas linhas, com um argumento por linha quando melhora a leitura. Use text blocks para SQL e `.formatted(...)` para mensagens parametrizadas. Mantenha mensagens e identificadores em ingles, como no codigo existente.
- Nao introduza anotacoes de DI, ORM ou magicamente escaneadas. A explicitude do fluxo e uma caracteristica do projeto.

## Sequencia de implementacao

Implemente cada funcionalidade nova de dentro para fora, nesta ordem. Nao comece pelo banco ou controller:

1. Modele primeiro o dominio: entidades/modelos, invariantes, normalizacao e validadores.
2. Defina os ports de entrada e saida e implemente o caso de uso (`Service`).
3. Escreva e execute os testes unitarios do modelo e do caso de uso antes da infraestrutura. Eles devem cobrir o comportamento principal e as falhas esperadas.
4. Somente depois implemente a infraestrutura necessaria: migration, adaptador Jdbi, DTO HTTP, controller, routes e composicao manual.
5. Por fim, escreva testes de integracao para a funcionalidade completa. O teste deve atravessar o caminho real HTTP -> controller -> use case -> Jdbi/Flyway/H2 e verificar tanto a resposta HTTP quanto o estado persistido.

Esse fluxo mantem a regra de negocio independente da infraestrutura e assegura que a integracao seja uma verificacao da aplicacao funcional, nao um substituto para os testes unitarios.

## Definicao obrigatoria de funcionalidade completa

Quando o usuario pedir uma funcionalidade, entregue-a integralmente. 
Nao declare uma feature como concluida, 
nao documente-a como pronta e nao crie commit `feat` enquanto qualquer componente abaixo estiver ausente:

1. Dominio: modelo, invariantes, normalizacao e validacoes.
2. Aplicacao: port de entrada, input/output, port de saida e service.
3. Persistencia: implementacao Jdbi de repository ou unit of work e migration Flyway quando houver alteracao de schema.
4. HTTP: DTOs, controller, rotas e composicao explicita em `Main`/bootstrap.
5. Testes: unitarios para dominio e service, mais integracao vertical HTTP -> controller -> use case -> Jdbi/Flyway/H2 para o comportamento principal e as falhas relevantes.
6. Verificacao: `mvn test` deve passar sem falhas.

Se um detalhe de negocio estiver genuinamente indefinido e impedir uma decisao segura, solicite a definicao antes de implementar. Fora isso, conclua todas as camadas antes de responder ao usuario.

## Testes

- Todo comportamento novo ou corrigido deve vir com teste na camada mais proxima: dominio/servico unitario para regras; integracao para contrato HTTP, banco ou transacao.
- Testes unitarios usam JUnit 5 e Mockito com `@ExtendWith(MockitoExtension.class)`, `@Mock`, stubs e verificacoes de colaboracao. Teste sucesso, entrada nula, erros de validacao acumulados, conflitos/not found e ausencia de chamadas ao repositorio em entradas invalidas.
- Testes de dominio constroem `ValidationNotification`, chamam a fabrica do modelo e validam normalizacao, estado criado e codigos/ordem de erros.
- Testes de integracao sao testes verticais da funcionalidade, nao testes isolados de controller ou repository. Criam `DatabaseFactory` com as properties de teste, executam as migrations Flyway, usam adaptadores Jdbi reais e sobem Javalin em `app.start(0)`. Enviam requisicoes com `java.net.http.HttpClient`, verificam status e payload Jackson e confirmam a persistencia, como nos exemplos de `src/test/java/com/playground/vacation/integration`.
- Em integracao, sempre pare `app` e feche `DatabaseComponents` em `@AfterEach`. Gere dados unicos com `UUID` para evitar colisao no H2 compartilhado durante a suite.
- Antes de entregar qualquer mudanca, rode `mvn test`.

## Checklist para um novo caso de uso/modulo

1. Defina comportamento e invariantes no modelo/validador de dominio.
2. Crie `port/in` (use case, input e output) e `port/out` para as dependencias necessarias.
3. Implemente o `Service` com dependencias por construtor e `UseCaseResult` para falhas esperadas.
4. Implemente o adaptador Jdbi e a migration, se houver persistencia.
5. Adicione DTO, controller e routes finos; registre-os em `Routes`.
6. Conecte tudo manualmente em `Main` e atualize a assinatura de `JavalinFactory` se necessario.
7. Adicione testes unitarios e/ou de integracao e execute `mvn test`.

## Entrega e Git

- Uma funcionalidade vertical so esta concluida quando todos os itens da definicao obrigatoria de funcionalidade completa estiverem atendidos e `mvn test` passar.
- Ao concluir uma funcionalidade nessas condicoes, crie imediatamente um commit Conventional Commits com escopo representativo, por exemplo `feat(inventory): register stock exits`.
- Nao misture funcionalidades independentes no mesmo commit. Refactors e manutencoes devem ter commits proprios, como `refactor(bootstrap): ...` ou `chore(repository): ...`.
