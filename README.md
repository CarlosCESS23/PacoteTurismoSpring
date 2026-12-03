# Pacote Turismo

O integrador recebe um destino em `POST /api/pacotes`. O `PacoteService` usa os quatro clientes HTTP para consultar os preços, monta um item por serviço e grava tudo no MySQL em uma transação. O JSON de resposta traz o ID, o destino, os itens e a soma dos preços.

## Executar localmente

Com Java 17 ou superior e Docker Compose, rode na raiz do projeto:

```bash
docker compose up -d mysql
```

Em outro terminal, inicie os quatro simuladores. Um comando Java abre os quatro servidores HTTP, cada um na sua porta:

```bash
java src/main/java/com/example/pacoteturismospring/SimuladorTurismo.java
```

| Serviço | Porta | Consulta | Preço para Belém |
| --- | --- | --- | ---: |
| Passagem aérea | 8081 | `GET /passagens?destino=Belém` | R$ 650,00 |
| Hotel | 8082 | `GET /hoteis?destino=Belém` | R$ 400,00 |
| Aluguel de carro | 8083 | `GET /carros?destino=Belém` | R$ 150,00 |
| Seguro viagem | 8084 | `GET /seguros?destino=Belém` | R$ 50,00 |

Se alguma porta estiver ocupada, passe uma porta inicial no comando do simulador. Por exemplo, acrescente `18081` para usar as portas 18081 a 18084 e atualize as quatro URLs em [application.properties](src/main/resources/application.properties).

Com o MySQL disponível, inicie a API na porta 8080:

```bash
./mvnw spring-boot:run
```

Crie um pacote pelo Bruno, Postman ou curl:

```bash
curl -i http://localhost:8080/api/pacotes \
  -H 'Content-Type: application/json' \
  -d '{"destino":"Belém"}'
```

A resposta é `201 Created` com quatro itens e total de R$ 1.250,00. Use o ID retornado no lugar de `1`:

```bash
curl -i http://localhost:8080/api/pacotes/1
curl -i -X DELETE http://localhost:8080/api/pacotes/1
curl -i http://localhost:8080/api/pacotes/1
```

A sequência retorna `200`, `204` e `404`. Também dá para testar a consulta de um serviço isoladamente:

```bash
curl -G http://localhost:8082/hoteis --data-urlencode 'destino=Belém'
```

## Testes automatizados

`./mvnw test` inicia a API, os quatro simuladores em portas livres e um banco H2 de teste. A suíte valida criação, preços, consulta, exclusão e a resposta para um destino sem oferta.

## Trocar pelos serviços da turma

Em [application.properties](src/main/resources/application.properties), ajuste as propriedades `api.<serviço>.url` para os IPs e as portas das equipes. As chaves de serviço são `passagens`, `hoteis`, `carros` e `seguros`. Cada uma aceita também `api.<serviço>.rota` e `api.<serviço>.campo-valor` (por padrão, `valor`).

Os clientes enviam `destino` como parâmetro de consulta. Se uma equipe usar outro filtro, como `codigoIBGE`, ajuste o cliente correspondente em [client](src/main/java/com/example/pacoteturismospring/client). Confirme o JSON de cada equipe. No contrato atual, o serviço aceita um objeto ou seleciona a primeira opção de uma lista.
