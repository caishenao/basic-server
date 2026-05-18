package com.basic.server.service;

import com.basic.server.model.asset.AssetModels.AssetInfo;
import com.basic.server.model.asset.AssetModels.CreateAssetRequest;
import com.basic.server.model.asset.AssetModels.ReturnAssetRequest;
import com.basic.server.model.asset.AssetModels.UseOrderRequest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AssetServiceTest {
    @Test
    void createsAssetWithCodeAndFlow() {
        AssetService service = new AssetService();
        Long categoryId = service.listCategories().get(0).getId();
        CreateAssetRequest request = new CreateAssetRequest();
        request.setAssetName("Test Asset");
        request.setCategoryId(categoryId);
        request.setPurchasePrice(new BigDecimal("1000"));

        AssetInfo asset = service.createAsset(request);

        assertTrue(asset.getAssetCode().contains(YearMonth.now().toString().replace("-", "")));
        assertEquals(AssetService.STATUS_IDLE, asset.getStatus());
        assertFalse(service.listFlows(asset.getId()).isEmpty());
    }

    @Test
    void useAndReturnAssetChangesStatus() {
        AssetService service = new AssetService();
        AssetInfo idleAsset = service.listAssets(null).getRecords().stream()
                .filter(asset -> asset.getStatus() == AssetService.STATUS_IDLE)
                .findFirst()
                .orElseThrow();

        UseOrderRequest useOrder = new UseOrderRequest();
        useOrder.setApplicantId(88L);
        useOrder.setApplicantName("Test User");
        useOrder.setDepartmentId(66L);
        useOrder.setDepartmentName("Test Department");
        useOrder.setAssetIds(List.of(idleAsset.getId()));
        service.createUseOrder(useOrder);

        AssetInfo used = (AssetInfo) service.getAssetDetail(idleAsset.getId()).get("asset");
        assertEquals(AssetService.STATUS_IN_USE, used.getStatus());

        ReturnAssetRequest returnRequest = new ReturnAssetRequest();
        returnRequest.setAssetId(idleAsset.getId());
        returnRequest.setReturnStatus("NORMAL");
        AssetInfo returned = service.returnAsset(returnRequest);

        assertEquals(AssetService.STATUS_IDLE, returned.getStatus());
    }

    @Test
    void depreciationIsIdempotentByMonth() {
        AssetService service = new AssetService();

        assertFalse(service.calculateDepreciation("2026-05").isEmpty());
        assertTrue(service.calculateDepreciation("2026-05").isEmpty());
    }
}
