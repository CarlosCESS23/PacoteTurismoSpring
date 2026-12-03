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
| Passagem aérea | 8081 | `GET /api/passagens?destino=Belém` | R$ 650,00 |
| Hotel | 8082 | `GET /api/hoteis?destino=Belém` | R$ 400,00 |
| Aluguel de carro | 8083 | `GET /api/carros?destino=Belém` | R$ 150,00 |
| Seguro viagem | 8084 | `GET /api/seguros?destino=Belém` | R$ 50,00 |

Se alguma porta estiver ocupada, passe uma porta inicial no comando do simulador. Por exemplo, acrescente `18081` para usar as portas 18081 a 18084 e atualize as quatro URLs em [application.properties](src/main/resources/application.properties).

Com o MySQL disponível, inicie a API na porta 8090:

```bash
./mvnw spring-boot:run
```

Crie um pacote pelo Bruno, Postman ou curl:

```bash
curl -i http://localhost:8090/api/pacotes \
  -H 'Content-Type: application/json' \
  -d '{"destino":"Belém"}'
```

A resposta é `201 Created` com quatro itens e total de R$ 1.250,00. O primeiro GET lista todos os pacotes. Para consultar ou excluir um pacote específico, use o ID retornado no lugar de `1`:

```bash
curl -i http://localhost:8090/api/pacotes
curl -i http://localhost:8090/api/pacotes/1
curl -i -X DELETE http://localhost:8090/api/pacotes/1
curl -i http://localhost:8090/api/pacotes/1
```

A sequência retorna `200`, `200`, `204` e `404`. Também dá para testar a consulta de um serviço isoladamente:

```bash
curl -G http://localhost:8082/api/hoteis --data-urlencode 'destino=Belém'
```

### Catálogo de teste

Cada serviço tem 30 ofertas fictícias, uma por destino. Faça um GET sem o filtro `destino` para listar todas as ofertas do serviço:

```bash
curl http://localhost:8081/api/passagens
curl http://localhost:8082/api/hoteis
curl http://localhost:8083/api/carros
curl http://localhost:8084/api/seguros
```

Copie o campo `destino` de qualquer oferta e use-o no corpo do `POST /api/pacotes`. Os quatro catálogos atendem às mesmas cidades. Alguns exemplos para conferir o total:

| Destino | Passagem | Hotel | Carro | Seguro | Total |
| --- | ---: | ---: | ---: | ---: | ---: |
| Belém | R$ 650 | R$ 400 | R$ 150 | R$ 50 | R$ 1.250 |
| Manaus | R$ 720 | R$ 360 | R$ 170 | R$ 55 | R$ 1.305 |
| Foz do Iguaçu | R$ 750 | R$ 405 | R$ 177 | R$ 56 | R$ 1.388 |

## Testes automatizados

`./mvnw test` inicia a API, os quatro simuladores em portas livres e um banco H2 de teste. A suíte cria um pacote para cada um dos 30 destinos, confere os itens e os totais e testa consulta, exclusão e a resposta para um destino sem oferta.

## Trocar pelos serviços da turma

O perfil [turma](src/main/resources/application-turma.properties) usa `http://192.168.137.120:8080/api/passagens` para passagem aérea. Hotel, carro e seguro continuam apontando para os simuladores. Inicie o simulador e rode a API com o perfil ativo:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=turma
```

Na IDE, defina `SPRING_PROFILES_ACTIVE=turma`. No Bruno, envie `POST http://localhost:8090/api/pacotes` com `{"destino":"Belém"}`. A API aérea devolve o catálogo com o campo `preco` e códigos como `BEL` em `destino`. O integrador converte a cidade para o código e usa a primeira passagem correspondente. Também há mapeamentos para Boa Vista, Macapá, Porto Velho e Palmas. Execute sem o perfil `turma` para usar os quatro simuladores.

Quando receber outra URL, descomente e ajuste `api.<serviço>.url`, `api.<serviço>.rota` e `api.<serviço>.campo-valor` no perfil `turma`. A URL base contém protocolo, IP e porta. A rota contém o caminho da API e começa com `/`. O campo de valor é o nome da chave de preço no JSON.

Os clientes de hotel, carro e seguro enviam `?destino={destino}`. Se outra equipe exigir `codigoIBGE`, devolver uma lista sem aplicar o filtro ou usar um JSON com campos aninhados, adapte o cliente correspondente em [client](src/main/java/com/example/pacoteturismospring/client). Confira o GET da equipe antes de testar a criação pelo integrador.
