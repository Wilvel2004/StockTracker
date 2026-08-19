package com.WilvelPineda.StockTracker.Client;

import com.WilvelPineda.StockTracker.DTO.Response.CryptoPriceResponse;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

@Component
public class CoinGeckoClient {

    private static final HttpClient CLIENT = HttpClient.newHttpClient();

    private final ObjectMapper objectMapper;


    public CoinGeckoClient(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }


    public CryptoPriceResponse getPrice(String marketId)
            throws IOException, InterruptedException {


        String url =
                "https://api.coingecko.com/api/v3/simple/price?ids="
                        + marketId
                        + "&vs_currencies=usd"
                        + "&include_24hr_change=true";


        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();


        HttpResponse<String> response =
                CLIENT.send(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                );


        System.out.println(response.body());


        // CoinGecko responde 429 cuando se excede el rate limit.
        // Hay que detectarlo ANTES de intentar interpretar el body como precios,
        // porque en ese caso el body no contiene el marketId sino un objeto "status".
        if (response.statusCode() == 429) {

            throw new IllegalStateException(
                    "CoinGecko rate limit exceeded. Inténtalo de nuevo en unos minutos."
            );
        }

        if (response.statusCode() != 200) {

            throw new IllegalStateException(
                    "CoinGecko request failed with status "
                            + response.statusCode()
                            + " for: " + marketId
            );
        }


        Map<String, Object> result =
                objectMapper.readValue(
                        response.body(),
                        Map.class
                );


        // Defensa extra: si por lo que sea CoinGecko devuelve 200 pero con
        // un cuerpo de error (por ejemplo, otros tipos de error de la API),
        // lo detectamos aquí en vez de confundirlo con "cripto no encontrada".
        if (result.containsKey("status")) {

            Object statusObj = result.get("status");

            if (statusObj instanceof Map) {

                Map<String, Object> status = (Map<String, Object>) statusObj;
                Object errorCode = status.get("error_code");
                Object errorMessage = status.get("error_message");

                throw new IllegalStateException(
                        "CoinGecko API error"
                                + (errorCode != null ? " (" + errorCode + ")" : "")
                                + (errorMessage != null ? ": " + errorMessage : "")
                );
            }
        }


        Object cryptoObj = result.get(marketId);

        if (!(cryptoObj instanceof Map)) {

            throw new IllegalArgumentException(
                    "Crypto not found in CoinGecko: " + marketId
            );
        }

        Map<String, Object> crypto = (Map<String, Object>) cryptoObj;


        Object price = crypto.get("usd");
        Object change = crypto.get("usd_24h_change");


        if (price == null) {

            throw new IllegalArgumentException(
                    "USD price not found for: " + marketId
            );
        }


        if (change == null) {

            throw new IllegalArgumentException(
                    "24h change not found for: " + marketId
            );
        }


        return new CryptoPriceResponse(
                Double.parseDouble(price.toString()),
                Double.parseDouble(change.toString())
        );
    }
}