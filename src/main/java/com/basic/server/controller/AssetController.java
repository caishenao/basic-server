package com.basic.server.controller;

import com.basic.server.common.Result;
import com.basic.server.model.asset.AssetModels.AssetCategory;
import com.basic.server.model.asset.AssetModels.AssetDashboard;
import com.basic.server.model.asset.AssetModels.AssetDepreciationRecord;
import com.basic.server.model.asset.AssetModels.AssetFlowRecord;
import com.basic.server.model.asset.AssetModels.AssetInfo;
import com.basic.server.model.asset.AssetModels.AssetInventoryItem;
import com.basic.server.model.asset.AssetModels.AssetInventoryTask;
import com.basic.server.model.asset.AssetModels.AssetQuery;
import com.basic.server.model.asset.AssetModels.AssetRepairRecord;
import com.basic.server.model.asset.AssetModels.AssetUseOrder;
import com.basic.server.model.asset.AssetModels.CreateAssetRequest;
import com.basic.server.model.asset.AssetModels.InventorySubmitRequest;
import com.basic.server.model.asset.AssetModels.InventoryTaskRequest;
import com.basic.server.model.asset.AssetModels.PageResult;
import com.basic.server.model.asset.AssetModels.RepairOrderRequest;
import com.basic.server.model.asset.AssetModels.ReturnAssetRequest;
import com.basic.server.model.asset.AssetModels.ScrapOrderRequest;
import com.basic.server.model.asset.AssetModels.TransferOrderRequest;
import com.basic.server.model.asset.AssetModels.UseOrderRequest;
import com.basic.server.service.AssetService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/assets")
public class AssetController {
    private final AssetService assetService;

    public AssetController(AssetService assetService) {
        this.assetService = assetService;
    }

    @GetMapping
    public Result<PageResult<AssetInfo>> listAssets(AssetQuery query) {
        return Result.success(assetService.listAssets(query));
    }

    @PostMapping
    public Result<AssetInfo> createAsset(@RequestBody CreateAssetRequest request) {
        return Result.success(assetService.createAsset(request));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.success(assetService.getAssetDetail(id));
    }

    @PutMapping("/{id}")
    public Result<AssetInfo> updateAsset(@PathVariable Long id, @RequestBody CreateAssetRequest request) {
        return Result.success(assetService.updateAsset(id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> deleteAsset(@PathVariable Long id) {
        assetService.deleteAsset(id);
        return Result.success(true);
    }

    @GetMapping("/dashboard")
    public Result<AssetDashboard> dashboard() {
        return Result.success(assetService.dashboard());
    }

    @GetMapping("/categories")
    public Result<List<AssetCategory>> categories() {
        return Result.success(assetService.listCategories());
    }

    @PostMapping("/categories")
    public Result<AssetCategory> createCategory(@RequestBody AssetCategory request) {
        return Result.success(assetService.createCategory(request));
    }

    @PutMapping("/categories/{id}")
    public Result<AssetCategory> updateCategory(@PathVariable Long id, @RequestBody AssetCategory request) {
        return Result.success(assetService.updateCategory(id, request));
    }

    @DeleteMapping("/categories/{id}")
    public Result<Boolean> deleteCategory(@PathVariable Long id) {
        assetService.deleteCategory(id);
        return Result.success(true);
    }

    @GetMapping("/flows")
    public Result<List<AssetFlowRecord>> flows(@RequestParam(required = false) Long assetId) {
        return Result.success(assetService.listFlows(assetId));
    }

    @GetMapping("/use-orders")
    public Result<List<AssetUseOrder>> useOrders() {
        return Result.success(assetService.listUseOrders());
    }

    @PostMapping("/use-orders")
    public Result<AssetUseOrder> createUseOrder(@RequestBody UseOrderRequest request) {
        return Result.success(assetService.createUseOrder(request));
    }

    @PostMapping("/return")
    public Result<AssetInfo> returnAsset(@RequestBody ReturnAssetRequest request) {
        return Result.success(assetService.returnAsset(request));
    }

    @PostMapping("/transfer-orders")
    public Result<List<AssetInfo>> transfer(@RequestBody TransferOrderRequest request) {
        return Result.success(assetService.transferAssets(request));
    }

    @GetMapping("/repair-orders")
    public Result<List<AssetRepairRecord>> repairRecords() {
        return Result.success(assetService.listRepairRecords());
    }

    @PostMapping("/repair-orders")
    public Result<AssetRepairRecord> createRepair(@RequestBody RepairOrderRequest request) {
        return Result.success(assetService.createRepairOrder(request));
    }

    @PostMapping("/repair-orders/{id}/complete")
    public Result<AssetRepairRecord> completeRepair(@PathVariable Long id, @RequestBody RepairOrderRequest request) {
        return Result.success(assetService.completeRepair(id, request));
    }

    @GetMapping("/inventory-tasks")
    public Result<List<AssetInventoryTask>> inventoryTasks() {
        return Result.success(assetService.listInventoryTasks());
    }

    @PostMapping("/inventory-tasks")
    public Result<AssetInventoryTask> createInventoryTask(@RequestBody InventoryTaskRequest request) {
        return Result.success(assetService.createInventoryTask(request));
    }

    @GetMapping("/inventory-tasks/{taskId}/items")
    public Result<List<AssetInventoryItem>> inventoryItems(@PathVariable Long taskId) {
        return Result.success(assetService.listInventoryItems(taskId));
    }

    @PostMapping("/inventory-tasks/{taskId}/items")
    public Result<List<AssetInventoryItem>> submitInventory(@PathVariable Long taskId, @RequestBody InventorySubmitRequest request) {
        return Result.success(assetService.submitInventoryItem(taskId, request));
    }

    @GetMapping("/depreciation")
    public Result<List<AssetDepreciationRecord>> depreciationRecords() {
        return Result.success(assetService.listDepreciationRecords());
    }

    @PostMapping("/depreciation/calculate")
    public Result<List<AssetDepreciationRecord>> calculateDepreciation(@RequestParam(required = false) String month) {
        return Result.success(assetService.calculateDepreciation(month));
    }

    @PostMapping("/scrap-orders")
    public Result<AssetInfo> scrap(@RequestBody ScrapOrderRequest request) {
        return Result.success(assetService.scrapAsset(request));
    }
}
