# Basket Service

Este projeto é um microsserviço de carrinho de compras (basket service) desenvolvido em Java com Spring Boot. Ele gerencia carrinhos de compras, produtos, pagamento e integração com uma API externa de produtos.

## O que este projeto faz

- Cria, atualiza, consulta e remove carrinhos de compras.
- Consulta produtos por meio de um cliente Feign para uma API externa (`PlatziStoreClient`).
- Calcula automaticamente o valor total do carrinho com base na quantidade e no preço dos produtos.
- Registra o carrinho como `OPEN` ao criar e muda para `SOLD` ao realizar o pagamento.
- Usa MongoDB para persistir os carrinhos.
- Usa Redis para cache de produtos e otimizar chamadas à API externa.

## Tecnologias usadas

- Java 25
- Spring Boot 4
- Spring Web MVC
- Spring Data MongoDB
- Spring Data Redis
- Spring Cache
- Spring Cloud OpenFeign
- Lombok

## Estrutura principal do projeto

- `BasketserviceApplication.java`
  - Classe principal do Spring Boot.
  - Habilita caching com `@EnableCaching`.
  - Habilita clientes Feign com `@EnableFeignClients`.

- `controller/`
  - `BasketController.java`: endpoints REST para gerenciamento do carrinho.
  - `ProductController.java`: endpoints REST para consulta de produtos.

- `service/`
  - `BasketService.java`: lógica de negócio do carrinho, cálculo de preço, atualização e pagamento.
  - `ProductService.java`: busca produtos da API externa e usa cache Redis para reduzir latência.

- `repository/`
  - `BasketRepository.java`: interface de persistência MongoDB para `Basket`.

- `entity/`
  - `Basket.java`: entidade de carrinho com `id`, cliente, produtos, total e status.
  - `Product.java`: modelo de produto usado dentro do carrinho.
  - `Status.java`: enum com estados do carrinho (`OPEN`, `SOLD`).
  - `PaymentMethod.java`: enum com métodos de pagamento (`PIX`, `DEBIT`, `CREDIT`).

- `controller/request/`
  - `BasketRequest.java`: dados enviados para criar ou atualizar o carrinho.
  - `ProductRequest.java`: dados do produto enviados dentro do carrinho.
  - `PaymentRequest.java`: informa o método de pagamento no checkout.

- `client/`
  - `PlatziStoreClient.java`: cliente Feign que consome a API externa de produtos.
  - `client/response/PlatziProductResponse.java`: modelo de resposta do serviço de produtos.

- `exceptions/`
  - `BusinessException.java`: exceção de regra de negócio.
  - `DataNotFoundException.java`: exceção quando carrinho não é encontrado.
  - `ControllerAdvice.java`: tratamento global de exceções para retornos HTTP apropriados.

## Como funciona o fluxo do carrinho

1. Um cliente solicita a criação do carrinho (`POST /basket`) enviando o `clientId` e uma lista de produtos.
2. O serviço verifica se já existe um carrinho aberto para o cliente e evita duplicidade.
3. Para cada produto enviado, o serviço consulta a API externa via `PlatziStoreClient`.
4. Cria-se o objeto `Product` com `id`, `title`, `price` e `quantity`.
5. O método `calculateTotalPrice()` de `Basket` soma o preço total de todos os itens.
6. O carrinho é salvo no MongoDB com status `OPEN`.

## Endpoints disponíveis

### Carrinho

- `GET /basket/{id}`
  - Retorna um carrinho existente por ID.

- `POST /basket`
  - Cria um novo carrinho.
  - Exemplo de payload:
    ```json
    {
      "clientId": 1,
      "products": [
        { "id": 1, "quantity": 2 },
        { "id": 2, "quantity": 1 }
      ]
    }
    ```

- `PUT /basket/{id}`
  - Atualiza os produtos de um carrinho existente.

- `PUT /basket/{id}/payment`
  - Marca o carrinho como pago e define o método de pagamento.
  - Exemplo de payload:
    ```json
    {
      "paymentMethod": "PIX"
    }
    ```

- `DELETE /basket/{id}`
  - Exclui um carrinho.

### Produtos

- `GET /products`
  - Busca todos os produtos disponíveis na API externa.

- `GET /products/{id}`
  - Busca um produto específico por ID na API externa.

## Configuração externa

No arquivo `application.yml` configuram-se:

- `spring.data.mongodb.uri`: conexão com MongoDB.
- `spring.data.redis.url`: conexão com Redis.
- `spring.cache.type`: modo de cache Redis.
- `basket.client.platzi`: URL da API externa de produtos (`https://api.escuelajs.co/api/v1`).

## Regras de negócio importantes

- Um cliente não pode ter mais de um carrinho `OPEN` ao mesmo tempo.
- Apenas após o pagamento o carrinho muda para `SOLD`.
- O total do carrinho é recalculado toda vez que os produtos são criados ou atualizados.
- Chamadas de produto são armazenadas em cache Redis para reduzir consumo de API externa.
- Exceções são tratadas globalmente para enviar `404 NOT FOUND` quando o carrinho não existe e `400 BAD REQUEST` quando uma regra de negócio é violada.

## Como rodar o projeto

1. Configure MongoDB em `mongodb://localhost:27017/basket-service`.
2. Configure Redis em `redis://:sa@localhost:6378`.
3. Execute o serviço com Maven:
   ```bash
   ./mvnw spring-boot:run
   ```

> Observação: os dados do produto vêm da API externa `https://api.escuelajs.co/api/v1`.

## Observações finais

Este microsserviço foi pensado para ser um componente de um ecossistema maior de e-commerce, onde o `BasketService` realiza a composição do pedido, integração com catálogo de produtos e persistência de estado do carrinho. Ele demonstra conceitos de microsserviços como API REST, persistência NoSQL, cache distribuído e comunicação via Feign.
