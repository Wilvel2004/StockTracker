package com.WilvelPineda.StockTracker.Service;

import com.WilvelPineda.StockTracker.DTO.Request.CreateAssetRequest;
import com.WilvelPineda.StockTracker.DTO.Response.AssetResponse;
import com.WilvelPineda.StockTracker.DTO.Response.MarketAssetResponse;
import com.WilvelPineda.StockTracker.Entity.Asset;
import com.WilvelPineda.StockTracker.Entity.AssetCatalog;
import com.WilvelPineda.StockTracker.repository.AssetCatalogRepository;
import com.WilvelPineda.StockTracker.repository.AssetRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Service
public class AssetService {

    private static final Logger log = LoggerFactory.getLogger(AssetService.class);

    private final AssetRepository assetRepository;
    private final MarketService marketService;
    private final AssetCatalogRepository assetCatalogRepository;

    public AssetService(
            AssetRepository assetRepository,
            MarketService marketService,
            AssetCatalogRepository assetCatalogRepository
    ) {
        this.assetRepository = assetRepository;
        this.marketService = marketService;
        this.assetCatalogRepository = assetCatalogRepository;
    }


    public AssetResponse createAsset(CreateAssetRequest request) {


        AssetCatalog catalog = assetCatalogRepository
                .findById(request.catalogId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Catalog asset not found"
                        )
                );


        if(assetRepository.existsBySymbol(catalog.getSymbol())){

            throw new IllegalArgumentException(
                    "Asset already exists"
            );
        }


        Asset asset = new Asset(
                catalog.getSymbol(),
                catalog.getName(),
                catalog.getType(),
                catalog.getMarketId()
        );


        Asset savedAsset = assetRepository.save(asset);


        return new AssetResponse(
                savedAsset.getId(),
                savedAsset.getSymbol(),
                savedAsset.getName(),
                savedAsset.getType(),
                savedAsset.getMarketId()
        );
    }

    public List<AssetResponse> getAssets() {

        List<Asset> assets = assetRepository.findAll();

        List<AssetResponse> responses = new ArrayList<>();

        for (Asset asset : assets) {

            responses.add(
                    new AssetResponse(
                            asset.getId(),
                            asset.getSymbol(),
                            asset.getName(),
                            asset.getType(),
                            asset.getMarketId()
                    )
            );
        }

        return responses;
    }


    public List<MarketAssetResponse> getMarketAssets() {

        List<Asset> assets = assetRepository.findAll();

        List<MarketAssetResponse> responses = new ArrayList<>();

        for (Asset asset : assets) {

            try {

                responses.add(
                        marketService.getMarketData(asset)
                );

            } catch (Exception e) {

                // Si un activo falla (rate limit, símbolo no disponible, etc.)
                // no debe tumbar toda la respuesta. Se devuelve sin precio
                // para que el resto de activos sí se actualicen con normalidad.
                log.warn(
                        "No se pudo obtener el precio de {}: {}",
                        asset.getSymbol(),
                        e.getMessage()
                );

                responses.add(
                        new MarketAssetResponse(
                                asset.getId(),
                                asset.getSymbol(),
                                asset.getName(),
                                asset.getType(),
                                null,
                                null
                        )
                );
            }
        }

        return responses;
    }

    public AssetResponse getAssetById(Long id) {

        Asset asset = assetRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Asset not found with id: " + id
                        )
                );


        return new AssetResponse(
                asset.getId(),
                asset.getSymbol(),
                asset.getName(),
                asset.getType(),
                asset.getMarketId()
        );
    }

    public void deleteAsset(Long id) {

        if (!assetRepository.existsById(id)) {

            throw new IllegalArgumentException(
                    "Asset not found with id: " + id
            );
        }


        assetRepository.deleteById(id);
    }
}