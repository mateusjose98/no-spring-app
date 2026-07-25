# No Spring App

Backend ERP em Java 21, organizado como monólito modular com arquitetura hexagonal e composição manual. Não utiliza Spring. A camada HTTP usa Javalin, a persistência usa Jdbi com HikariCP e o schema é versionado pelo Flyway.

## Visão geral

O projeto possui os módulos de usuários, fornecedores, produtos e estoque. As dependências são ligadas explicitamente em `Main`; o domínio não depende de HTTP, Jdbi ou SQL.

```text
HTTP -> controller -> caso de uso -> port/out -> adaptador Jdbi
                         |
                       domínio
```

Principais tecnologias:

* Java 21 e Maven
* Javalin 7 e Jackson
* Jdbi, HikariCP, Flyway e H2
* Argon2 para hashing de senhas
* JWT assinado com chave EC P-256
* JUnit 5 e Mockito

## Requisitos e execução

Requer JDK 21 e Maven 3.9 ou superior.

```bash
# Executa a aplicação localmente em http://localhost:8080
mvn clean compile exec:java

# Executa a suíte de testes
mvn test

# Gera o JAR executável com dependências
mvn clean package
```

O ambiente local usa H2 em arquivo em `./data/vacation`. Os testes usam H2 em memória. As migrations são aplicadas automaticamente na inicialização.

Também há um `Dockerfile` multiestágio. A imagem resultante expõe a porta `8080`, executa como usuário não privilegiado e consulta `GET /health` no health check.

## Configuração

As propriedades ficam em `src/main/resources/application.properties`.

| Grupo | Propriedades relevantes |
| --- | --- |
| Aplicação | `application.name`, `application.version` |
| HTTP | `server.port`, `server.max-request-size-bytes`, `server.cors.allowed-origins`, `server.cors.allow-credentials`, `server.secure-cookie` |
| Banco | `database.url`, `database.username`, `database.password`, `database.pool.*` |
| JWT | `security.jwt.issuer`, `security.jwt.audience`, `security.jwt.access-token-seconds`, `security.jwt.refresh-token-days`, `security.jwt.private-key-base64`, `security.jwt.public-key-base64` |
| Login | `security.login.max-attempts`, `security.login.lockout-seconds` |
| Administrador inicial | `security.bootstrap-admin.email`, `security.bootstrap-admin.password` |

Se as chaves JWT não forem configuradas, a aplicação gera uma chave EC efêmera na inicialização. Para manter tokens válidos entre reinicializações, configure o par de chaves Base64. Em produção, use HTTPS, defina `server.secure-cookie=true` e substitua ou remova as credenciais padrão do administrador inicial antes da implantação.

Na primeira inicialização, quando configurado e inexistente, o administrador recebe todas as permissões. A senha é armazenada com Argon2.

## Autenticação e autorização

As únicas rotas públicas são `GET /health`, `POST /auth/login` e `POST /auth/refresh`. Todas as demais exigem `Authorization: Bearer <accessToken>`.

O access token é um JWT de curta duração. O refresh token é enviado no cookie `HttpOnly`, `SameSite=Strict`, restrito ao caminho `/auth/refresh`. Logout invalida a sessão atual e revoga o JWT atual em memória; logout global invalida todas as sessões do usuário por versão de sessão.

O filtro de segurança também rejeita token expirado, revogado ou inválido, sessão inativa, usuário inexistente, conta bloqueada ou desabilitada e token emitido para uma versão de sessão antiga.

Permissões disponíveis:

* `USER_READ`
* `USER_WRITE`
* `USER_SELF_WRITE`
* `USER_DELETE`
* `USER_SELF_DELETE`
* `INVENTORY_READ`
* `INVENTORY_WRITE`

Atualmente `POST /users` exige `USER_WRITE`. As demais rotas protegidas exigem autenticação válida; ainda não há checagem granular de permissão para fornecedores, produtos e estoque.

### Fluxo de login

```http
POST /auth/login
Content-Type: application/json

{
  "email": "admin@local.test",
  "password": "change-me-before-production"
}
```

Em sucesso, a resposta contém o access token e também define o cookie de refresh token.

```json
{
  "success": true,
  "data": {
    "accessToken": "<jwt>",
    "tokenType": "Bearer",
    "expiresIn": 600
  },
  "errors": []
}
```

Senhas devem ter entre 8 e 128 caracteres e não podem estar na lista de senhas comuns bloqueadas. Tentativas de login são limitadas por e-mail conforme as propriedades de login.

## API HTTP

| Método e rota | Autenticação | Descrição |
| --- | --- | --- |
| `GET /health` | Pública | Retorna status, nome, versão e timestamp da aplicação. |
| `POST /auth/login` | Pública | Autentica por e-mail e senha, cria sessão e retorna access token. |
| `POST /auth/refresh` | Pública, cookie | Renova access token e rotaciona o refresh token. |
| `POST /auth/logout` | Bearer | Encerra a sessão atual e limpa o cookie de refresh token. |
| `POST /auth/logout/all` | Bearer | Encerra todas as sessões do usuário atual. |
| `POST /users` | Bearer, `USER_WRITE` | Cria usuário. |
| `GET /users/{id}` | Bearer | Consulta usuário por UUID. |
| `POST /suppliers` | Bearer | Cria fornecedor. |
| `POST /products` | Bearer | Cria produto. |
| `POST /inventory/entries` | Bearer | Registra entrada de estoque. |
| `POST /inventory/exits` | Bearer | Registra saída de estoque. |

### Contratos de criação e movimentação

| Rota | Corpo da requisição | Regras principais |
| --- | --- | --- |
| `POST /users` | `name`, `email`, `password`, `permissions` opcional | Nome de 3 a 150 caracteres; e-mail único; senha válida; permissões são valores da enumeração listada acima. |
| `POST /suppliers` | `name`, `taxId`, `email` | Documento com 11 ou 14 dígitos, documento e e-mail únicos. |
| `POST /products` | `supplierId`, `sku`, `name`, `description`, `price` | Fornecedor deve existir; SKU único, em maiúsculas, até 50 caracteres; preço positivo com até duas casas decimais. |
| `POST /inventory/entries` | `productId`, `userId`, `quantity`, `reason` | Produto e usuário devem existir; quantidade positiva. |
| `POST /inventory/exits` | `productId`, `userId`, `quantity`, `reason` | Mesmas regras da entrada e saldo suficiente. |

Produtos, fornecedores e usuários são normalizados antes da validação. Por exemplo, e-mails são convertidos para minúsculas, documentos mantêm apenas dígitos e SKU é convertido para maiúsculas.

Movimentações de estoque usam transação e bloqueio de saldo. Uma saída sem estoque suficiente retorna `INVENTORY_INSUFFICIENT_STOCK` e não altera o banco.

Os casos de uso `FindProductUseCase` e `GetSupplierUseCase` possuem implementação interna, mas ainda não têm rota HTTP pública.

## Respostas e erros

Todas as respostas de negócio seguem o mesmo envelope:

```json
{
  "success": true,
  "data": {},
  "errors": []
}
```

Em falha, `success` é `false`, `data` é `null` e `errors` contém itens com `code`, `field` e `message`.

| Status | Situação |
| --- | --- |
| 200 | Operação concluída ou autenticação concluída. |
| 201 | Recurso ou movimentação criado. |
| 400 | Corpo JSON ou parâmetro de rota inválido. |
| 401 | Credencial, token ou sessão inválidos. |
| 403 | Usuário autenticado sem permissão necessária. |
| 404 | Recurso ou rota não encontrado. |
| 409 | Conflito de unicidade. |
| 422 | Violação de validação ou regra de negócio esperada. |
| 500 | Falha inesperada. |

## Estrutura do código

```text
src/main/java/com/playground/vacation/
├── Main.java                     composição explícita e shutdown
├── bootstrap/                    HTTP, banco, Flyway, rotas e segurança
├── shared/                       contratos e serviços reutilizáveis
└── core/
    └── <módulo>/
        ├── domain/               modelo e validações de domínio
        ├── application/port/in/  casos de uso e contratos de entrada
        ├── application/port/out/ dependências da aplicação
        ├── application/service/  implementação dos casos de uso
        └── adapter/              HTTP e Jdbi
```

## Testes

```bash
mvn test
```

A suíte cobre domínio, serviços e integrações verticais HTTP, Jdbi, Flyway e H2, incluindo autenticação, renovação de token, logout, criação de usuários e movimentações de estoque.
