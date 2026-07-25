# No Spring App

Backend ERP em Java 21, monolito modular com arquitetura hexagonal e composição manual. Não utiliza Spring: HTTP é Javalin, persistência é Jdbi/HikariCP e o schema é versionado por Flyway.

## Executar

Requer JDK 21 e Maven 3.9+.

```bash
mvn clean compile exec:java
mvn test
mvn clean package
```

O servidor inicia na porta `8080` por padrão. Todas as respostas de negócio usam:

```json
{ "success": true, "data": {}, "errors": [] }
```

Em falhas, `success` é `false`, `data` é `null` e `errors` contém itens `{ "code", "field", "message" }`. Status: 400 para requisição inválida, 404 para não encontrado, 409 para conflito, 422 para validação e 500 para falhas inesperadas.

## Especificação dos casos de uso

### Criar usuário — `CreateUserUseCase`

**Acesso:** `POST /users`.

**Entrada:** `name` é o nome (3 a 150 caracteres); `email` é o e-mail único do usuário; `permissions` é uma lista opcional de permissões. Nome é removido de espaços externos; e-mail é removido de espaços e normalizado para minúsculas. Quando omitida, a lista de permissões inicia vazia.

**Saída de sucesso (201):** `id` UUID, `name`, `email`, `active: true`, `permissions` e `createdAt` em ISO-8601.

**Caminho padrão:** valida os dados, verifica se o e-mail já existe, cria o usuário ativo e o persiste.

**Caminhos alternativos:** nome ausente, curto ou longo; e-mail ausente, longo ou inválido retornam 422 (`USER_*`). E-mail já cadastrado retorna 409 `USER_EMAIL_ALREADY_EXISTS` no campo `email`.

### Consultar usuário por ID — `GetUserByIdUseCase`

**Acesso:** `GET /users/{id}`.

**Entrada:** `id` é um UUID no path.

**Saída de sucesso (200):** `id`, `name`, `email`, `active`, `permissions` e `createdAt`.

**Caminho padrão:** procura o usuário pelo identificador e devolve seu estado atual.

**Caminhos alternativos:** UUID malformado retorna 400 `USER_ID_INVALID`; ID nulo no caso de uso retorna 422 `USER_ID_REQUIRED`; usuário inexistente retorna 404 `USER_NOT_FOUND`.

### Permissões iniciais de usuário

As permissões são valores de domínio persistidos por usuário e retornados pela API. Elas ainda **não** ativam autenticação, autorização de endpoints, controle de sessão ou qualquer decisão de segurança.

- `USER_READ` — consultar/listar outros usuários.
- `USER_WRITE` — criar ou alterar outros usuários.
- `USER_SELF_WRITE` — criar ou alterar o próprio usuário.
- `USER_DELETE` — excluir outros usuários.
- `USER_SELF_DELETE` — excluir o próprio usuário.
- `INVENTORY_READ` — consultar o estoque.
- `INVENTORY_WRITE` — criar ou alterar movimentações de estoque.

### Criar fornecedor — `CreateSupplierUseCase`

**Acesso:** `POST /suppliers`.

**Entrada:** `name` (obrigatório, até 150 caracteres), `taxId` (CPF/CNPJ com 11 ou 14 dígitos) e `email`. O documento mantém somente dígitos; nome tem espaços normalizados; e-mail é convertido para minúsculas.

**Saída de sucesso (201):** `id`, `name`, `taxId`, `email`, `active: true` e `createdAt`.

**Caminho padrão:** valida e normaliza o fornecedor, assegura unicidade de documento e e-mail e grava o cadastro.

**Caminhos alternativos:** campos obrigatórios/formatos inválidos retornam 422 (`SUPPLIER_*`); documento repetido retorna 409 `SUPPLIER_TAX_ID_ALREADY_EXISTS`; e-mail repetido retorna 409 `SUPPLIER_EMAIL_ALREADY_EXISTS`.

### Criar produto — `CreateProductUseCase`

**Acesso:** `POST /products`.

**Entrada:** `supplierId` UUID obrigatório; `sku` único, até 50 caracteres, composto por letras maiúsculas, números, `.`, `_` ou `-`; `name` obrigatório até 150; `description` até 500; `price` positivo com no máximo duas casas decimais. SKU vira maiúsculo e textos têm espaços normalizados.

**Saída de sucesso (201):** `id`, `supplierId`, `sku`, `name`, `description`, `price`, `active: true` e `createdAt`.

**Caminho padrão:** valida os dados, confirma que o fornecedor existe, assegura SKU único e persiste o produto.

**Caminhos alternativos:** validações de campo retornam 422 (`PRODUCT_*`); fornecedor inexistente retorna 404 `PRODUCT_SUPPLIER_NOT_FOUND`; SKU repetido retorna 409 `PRODUCT_SKU_ALREADY_EXISTS`.

### Registrar entrada de estoque — `RegisterStockEntryUseCase`

**Acesso:** `POST /inventory/entries`.

**Entrada:** `productId` e `userId` UUIDs obrigatórios; `quantity` inteiro positivo; `reason` obrigatório, até 250 caracteres, com espaços normalizados.

**Saída de sucesso (201):** `movementId`, `productId`, `userId`, `quantityAdded`, `currentQuantity` e `createdAt`.

**Caminho padrão:** valida produto e usuário, bloqueia o saldo do produto na transação, cria movimento `ENTRY`, cria ou atualiza o saldo e confirma ambas as gravações atomicamente.

**Caminhos alternativos:** campos inválidos retornam 422 (`INVENTORY_*`); produto ou usuário inexistente retornam 404 (`INVENTORY_PRODUCT_NOT_FOUND` ou `INVENTORY_USER_NOT_FOUND`). Nenhum movimento ou saldo é gravado em falha.

### Registrar saída de estoque — `RegisterStockExitUseCase`

**Acesso:** `POST /inventory/exits`.

**Entrada:** os mesmos campos da entrada: `productId`, `userId`, `quantity` e `reason`.

**Saída de sucesso (201):** `movementId`, `productId`, `userId`, `quantityRemoved`, `currentQuantity` e `createdAt`.

**Caminho padrão:** valida produto, usuário e dados da movimentação; bloqueia o saldo na transação; grava movimento `EXIT` e reduz o saldo.

**Caminhos alternativos:** validações e recursos inexistentes seguem os mesmos códigos da entrada. Saldo inexistente ou inferior à quantidade solicitada retorna 422 `INVENTORY_INSUFFICIENT_STOCK`; o banco não é alterado.

### Casos de uso internos ainda não publicados por HTTP

`FindProductUseCase` consulta produtos por ID ou por trecho do nome. `GetSupplierUseCase` consulta fornecedores por ID ou documento fiscal. Ambos possuem implementação e testes unitários, mas não estão conectados ao `Main` nem têm rotas HTTP registradas; portanto, não fazem parte da API pública atual.

## Operação técnica

`GET /health` responde 200 com `status: "UP"`, nome, versão e timestamp da aplicação. Corpo JSON inválido retorna 400; rota inexistente retorna 404; falhas inesperadas retornam 500, sempre no envelope padrão.

## Estrutura

Cada módulo segue `core/<module>/domain`, `application/port/in`, `application/port/out`, `application/service` e `adapter/in|out`. `Main` faz a composição explícita; o domínio não depende de Javalin, Jdbi ou SQL.
