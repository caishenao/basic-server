package com.basic.server.service;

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
import com.basic.server.model.asset.AssetModels.StatPoint;
import com.basic.server.model.asset.AssetModels.TransferOrderRequest;
import com.basic.server.model.asset.AssetModels.UseOrderRequest;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AssetService {
    public static final int STATUS_DRAFT = 0;
    public static final int STATUS_IN_STOCK = 1;
    public static final int STATUS_IDLE = 2;
    public static final int STATUS_IN_USE = 3;
    public static final int STATUS_TRANSFERRING = 4;
    public static final int STATUS_REPAIRING = 5;
    public static final int STATUS_ABNORMAL = 6;
    public static final int STATUS_PENDING_SCRAP = 7;
    public static final int STATUS_SCRAPPED = 8;
    public static final int STATUS_LOST = 9;
    public static final int STATUS_FROZEN = 10;

    private final AtomicLong idGenerator = new AtomicLong(10000);
    private final AtomicLong categoryIdGenerator = new AtomicLong(1000);
    private final AtomicLong orderIdGenerator = new AtomicLong(20000);
    private final AtomicLong flowIdGenerator = new AtomicLong(30000);
    private final AtomicLong repairIdGenerator = new AtomicLong(40000);
    private final AtomicLong inventoryIdGenerator = new AtomicLong(50000);
    private final AtomicLong depreciationIdGenerator = new AtomicLong(60000);
    private final Map<Long, AssetCategory> categories = new ConcurrentHashMap<>();
    private final Map<Long, AssetInfo> assets = new ConcurrentHashMap<>();
    private final Map<Long, AssetUseOrder> useOrders = new ConcurrentHashMap<>();
    private final Map<Long, AssetRepairRecord> repairRecords = new ConcurrentHashMap<>();
    private final Map<Long, AssetInventoryTask> inventoryTasks = new ConcurrentHashMap<>();
    private final Map<Long, AssetInventoryItem> inventoryItems = new ConcurrentHashMap<>();
    private final Map<Long, AssetDepreciationRecord> depreciationRecords = new ConcurrentHashMap<>();
    private final List<AssetFlowRecord> flows = new ArrayList<>();
    private final Map<String, AtomicLong> codeSequences = new ConcurrentHashMap<>();

    public AssetService() {
        seed();
    }

    public PageResult<AssetInfo> listAssets(AssetQuery query) {
        AssetQuery safeQuery = query == null ? new AssetQuery() : query;
        int pageNo = Math.max(safeQuery.getPageNo() == null ? 1 : safeQuery.getPageNo(), 1);
        int pageSize = Math.min(Math.max(safeQuery.getPageSize() == null ? 20 : safeQuery.getPageSize(), 1), 200);

        List<AssetInfo> filtered = assets.values().stream()
                .filter(asset -> !Boolean.TRUE.equals(asset.getDeleted()))
                .filter(asset -> contains(asset.getAssetCode(), safeQuery.getAssetCode()))
                .filter(asset -> contains(asset.getAssetName(), safeQuery.getAssetName()))
                .filter(asset -> equalsValue(asset.getCategoryId(), safeQuery.getCategoryId()))
                .filter(asset -> equalsValue(asset.getStatus(), safeQuery.getStatus()))
                .filter(asset -> equalsValue(asset.getDepartmentId(), safeQuery.getDepartmentId()))
                .filter(asset -> equalsValue(asset.getUserId(), safeQuery.getUserId()))
                .filter(asset -> equalsValue(asset.getWarehouseId(), safeQuery.getWarehouseId()))
                .filter(asset -> equalsValue(asset.getLocationId(), safeQuery.getLocationId()))
                .filter(asset -> matchDepreciation(asset, safeQuery.getDepreciationRequired()))
                .sorted(Comparator.comparing(AssetInfo::getId).reversed())
                .collect(Collectors.toList());

        PageResult<AssetInfo> result = new PageResult<>();
        result.setTotal(filtered.size());
        int from = Math.min((pageNo - 1) * pageSize, filtered.size());
        int to = Math.min(from + pageSize, filtered.size());
        result.setRecords(filtered.subList(from, to));
        return result;
    }

    public AssetInfo createAsset(CreateAssetRequest request) {
        require(request != null, "request is required");
        require(StringUtils.hasText(request.getAssetName()), "assetName is required");
        AssetCategory category = categories.get(request.getCategoryId());
        require(category != null, "category does not exist");

        LocalDateTime now = LocalDateTime.now();
        AssetInfo asset = new AssetInfo();
        asset.setId(idGenerator.incrementAndGet());
        asset.setAssetName(request.getAssetName());
        asset.setCategoryId(category.getId());
        asset.setCategoryName(category.getCategoryName());
        asset.setAssetCode(generateAssetCode(category.getCategoryCode()));
        asset.setAssetType(valueOrDefault(request.getAssetType(), category.getAssetType()));
        asset.setBrand(request.getBrand());
        asset.setModel(request.getModel());
        asset.setSerialNumber(request.getSerialNumber());
        asset.setSourceType(valueOrDefault(request.getSourceType(), "PURCHASE"));
        asset.setPurchaseDate(request.getPurchaseDate() == null ? LocalDate.now() : request.getPurchaseDate());
        asset.setPurchasePrice(money(request.getPurchasePrice()));
        asset.setOriginalValue(money(request.getOriginalValue() == null ? request.getPurchasePrice() : request.getOriginalValue()));
        asset.setResidualRate(request.getResidualRate() == null ? category.getDefaultResidualRate() : request.getResidualRate());
        asset.setUsefulLifeMonth(request.getUsefulLifeMonth() == null ? category.getDefaultLifeMonth() : request.getUsefulLifeMonth());
        asset.setWarehouseId(request.getWarehouseId());
        asset.setWarehouseName(valueOrDefault(request.getWarehouseName(), "Main Warehouse"));
        asset.setLocationId(request.getLocationId());
        asset.setLocationName(valueOrDefault(request.getLocationName(), "A-Asset Room"));
        asset.setDepartmentId(request.getDepartmentId());
        asset.setDepartmentName(request.getDepartmentName());
        asset.setUserId(request.getUserId());
        asset.setUserName(request.getUserName());
        asset.setResponsibleUserId(request.getResponsibleUserId());
        asset.setResponsibleUserName(request.getResponsibleUserName());
        asset.setStatus(request.getStatus() == null ? STATUS_IDLE : request.getStatus());
        asset.setQrCode("/mobile/assets/" + asset.getId());
        asset.setRemark(request.getRemark());
        asset.setCreateTime(now);
        asset.setUpdateTime(now);
        refreshFinance(asset);
        assets.put(asset.getId(), asset);
        appendFlow(asset, "CREATE", null, asset.getStatus(), null, "asset created");
        return asset;
    }

    public AssetInfo updateAsset(Long id, CreateAssetRequest request) {
        AssetInfo asset = getAsset(id);
        if (StringUtils.hasText(request.getAssetName())) {
            asset.setAssetName(request.getAssetName());
        }
        if (request.getCategoryId() != null) {
            AssetCategory category = categories.get(request.getCategoryId());
            require(category != null, "category does not exist");
            asset.setCategoryId(category.getId());
            asset.setCategoryName(category.getCategoryName());
        }
        asset.setBrand(pick(request.getBrand(), asset.getBrand()));
        asset.setModel(pick(request.getModel(), asset.getModel()));
        asset.setSerialNumber(pick(request.getSerialNumber(), asset.getSerialNumber()));
        asset.setDepartmentId(pick(request.getDepartmentId(), asset.getDepartmentId()));
        asset.setDepartmentName(pick(request.getDepartmentName(), asset.getDepartmentName()));
        asset.setUserId(pick(request.getUserId(), asset.getUserId()));
        asset.setUserName(pick(request.getUserName(), asset.getUserName()));
        asset.setLocationId(pick(request.getLocationId(), asset.getLocationId()));
        asset.setLocationName(pick(request.getLocationName(), asset.getLocationName()));
        asset.setWarehouseId(pick(request.getWarehouseId(), asset.getWarehouseId()));
        asset.setWarehouseName(pick(request.getWarehouseName(), asset.getWarehouseName()));
        if (request.getOriginalValue() != null) {
            asset.setOriginalValue(money(request.getOriginalValue()));
        }
        if (request.getResidualRate() != null) {
            asset.setResidualRate(request.getResidualRate());
        }
        if (request.getUsefulLifeMonth() != null) {
            asset.setUsefulLifeMonth(request.getUsefulLifeMonth());
        }
        asset.setRemark(pick(request.getRemark(), asset.getRemark()));
        asset.setUpdateTime(LocalDateTime.now());
        refreshFinance(asset);
        return asset;
    }

    public Map<String, Object> getAssetDetail(Long id) {
        AssetInfo asset = getAsset(id);
        Map<String, Object> detail = new HashMap<>();
        detail.put("asset", asset);
        detail.put("flows", listFlows(id));
        detail.put("repairs", repairRecords.values().stream()
                .filter(record -> Objects.equals(record.getAssetId(), id))
                .sorted(Comparator.comparing(AssetRepairRecord::getId).reversed())
                .collect(Collectors.toList()));
        detail.put("depreciations", depreciationRecords.values().stream()
                .filter(record -> Objects.equals(record.getAssetId(), id))
                .sorted(Comparator.comparing(AssetDepreciationRecord::getDepreciationMonth).reversed())
                .collect(Collectors.toList()));
        detail.put("inventoryItems", inventoryItems.values().stream()
                .filter(item -> Objects.equals(item.getAssetId(), id))
                .sorted(Comparator.comparing(AssetInventoryItem::getId).reversed())
                .collect(Collectors.toList()));
        return detail;
    }

    public void deleteAsset(Long id) {
        AssetInfo asset = getAsset(id);
        require(asset.getStatus() == STATUS_DRAFT, "only draft assets can be deleted");
        asset.setDeleted(true);
        asset.setUpdateTime(LocalDateTime.now());
    }

    public List<AssetCategory> listCategories() {
        return categories.values().stream()
                .sorted(Comparator.comparing(AssetCategory::getSortOrder).thenComparing(AssetCategory::getId))
                .collect(Collectors.toList());
    }

    public AssetCategory createCategory(AssetCategory request) {
        require(StringUtils.hasText(request.getCategoryCode()), "categoryCode is required");
        require(StringUtils.hasText(request.getCategoryName()), "categoryName is required");
        require(categories.values().stream().noneMatch(category -> category.getCategoryCode().equals(request.getCategoryCode())), "categoryCode already exists");
        LocalDateTime now = LocalDateTime.now();
        request.setId(categoryIdGenerator.incrementAndGet());
        request.setCreateTime(now);
        request.setUpdateTime(now);
        if (request.getStatus() == null) {
            request.setStatus(1);
        }
        if (request.getDefaultResidualRate() == null) {
            request.setDefaultResidualRate(BigDecimal.ZERO);
        }
        categories.put(request.getId(), request);
        return request;
    }

    public AssetCategory updateCategory(Long id, AssetCategory request) {
        AssetCategory category = categories.get(id);
        require(category != null, "category does not exist");
        category.setCategoryName(pick(request.getCategoryName(), category.getCategoryName()));
        category.setAssetType(pick(request.getAssetType(), category.getAssetType()));
        category.setDepreciationRequired(pick(request.getDepreciationRequired(), category.getDepreciationRequired()));
        category.setDefaultLifeMonth(pick(request.getDefaultLifeMonth(), category.getDefaultLifeMonth()));
        category.setDefaultResidualRate(pick(request.getDefaultResidualRate(), category.getDefaultResidualRate()));
        category.setOneItemOneCode(pick(request.getOneItemOneCode(), category.getOneItemOneCode()));
        category.setSortOrder(pick(request.getSortOrder(), category.getSortOrder()));
        category.setStatus(pick(request.getStatus(), category.getStatus()));
        category.setUpdateTime(LocalDateTime.now());
        return category;
    }

    public void deleteCategory(Long id) {
        require(assets.values().stream().noneMatch(asset -> Objects.equals(asset.getCategoryId(), id) && !Boolean.TRUE.equals(asset.getDeleted())), "category is referenced by assets");
        categories.remove(id);
    }

    public AssetDashboard dashboard() {
        List<AssetInfo> activeAssets = assets.values().stream()
                .filter(asset -> !Boolean.TRUE.equals(asset.getDeleted()))
                .collect(Collectors.toList());
        AssetDashboard dashboard = new AssetDashboard();
        dashboard.setTotalAssets(activeAssets.size());
        dashboard.setOriginalValue(sum(activeAssets, AssetInfo::getOriginalValue));
        dashboard.setNetValue(sum(activeAssets, AssetInfo::getNetValue));
        dashboard.setInUseAssets(countByStatus(activeAssets, STATUS_IN_USE));
        dashboard.setIdleAssets(countByStatus(activeAssets, STATUS_IDLE));
        dashboard.setRepairingAssets(countByStatus(activeAssets, STATUS_REPAIRING));
        dashboard.setPendingScrapAssets(countByStatus(activeAssets, STATUS_PENDING_SCRAP));
        YearMonth currentMonth = YearMonth.now();
        dashboard.setMonthNewAssets(activeAssets.stream().filter(asset -> asset.getCreateTime() != null && YearMonth.from(asset.getCreateTime()).equals(currentMonth)).count());
        dashboard.setMonthScrapAssets(activeAssets.stream().filter(asset -> asset.getStatus() == STATUS_SCRAPPED && asset.getUpdateTime() != null && YearMonth.from(asset.getUpdateTime()).equals(currentMonth)).count());
        dashboard.setStatusStats(groupStats(activeAssets, asset -> statusName(asset.getStatus())));
        dashboard.setCategoryStats(groupStats(activeAssets, AssetInfo::getCategoryName));
        dashboard.setDepartmentStats(groupStats(activeAssets, asset -> valueOrDefault(asset.getDepartmentName(), "Unassigned")));
        dashboard.setValueTrend(buildValueTrend(activeAssets));
        return dashboard;
    }

    public AssetUseOrder createUseOrder(UseOrderRequest request) {
        require(request.getAssetIds() != null && !request.getAssetIds().isEmpty(), "assetIds are required");
        AssetUseOrder order = new AssetUseOrder();
        order.setId(orderIdGenerator.incrementAndGet());
        order.setOrderNo(nextOrderNo("LY"));
        order.setApplicantId(request.getApplicantId());
        order.setApplicantName(valueOrDefault(request.getApplicantName(), "Default User"));
        order.setDepartmentId(request.getDepartmentId());
        order.setDepartmentName(valueOrDefault(request.getDepartmentName(), "Administration"));
        order.setUseReason(request.getUseReason());
        order.setExpectedReturnDate(request.getExpectedReturnDate());
        order.setAssetIds(new ArrayList<>(request.getAssetIds()));
        order.setStatus(2);
        order.setApproveStatus(2);
        order.setCreateTime(LocalDateTime.now());
        order.setUpdateTime(LocalDateTime.now());
        useOrders.put(order.getId(), order);

        for (Long assetId : request.getAssetIds()) {
            AssetInfo asset = getAsset(assetId);
            require(asset.getStatus() == STATUS_IN_STOCK || asset.getStatus() == STATUS_IDLE, "only stock or idle assets can be used");
            Integer before = asset.getStatus();
            asset.setStatus(STATUS_IN_USE);
            asset.setDepartmentId(order.getDepartmentId());
            asset.setDepartmentName(order.getDepartmentName());
            asset.setUserId(order.getApplicantId());
            asset.setUserName(order.getApplicantName());
            asset.setLocationId(pick(request.getLocationId(), asset.getLocationId()));
            asset.setLocationName(pick(request.getLocationName(), asset.getLocationName()));
            asset.setUpdateTime(LocalDateTime.now());
            refreshStatusName(asset);
            appendFlow(asset, "USE", before, STATUS_IN_USE, order.getId(), "use order " + order.getOrderNo());
        }
        return order;
    }

    public AssetInfo returnAsset(ReturnAssetRequest request) {
        AssetInfo asset = getAsset(request.getAssetId());
        require(asset.getStatus() == STATUS_IN_USE, "only in-use assets can be returned");
        Integer before = asset.getStatus();
        String returnStatus = valueOrDefault(request.getReturnStatus(), "NORMAL").toUpperCase();
        if ("NORMAL".equals(returnStatus)) {
            asset.setStatus(STATUS_IDLE);
            asset.setUserId(null);
            asset.setUserName(null);
        } else if ("FAULT".equals(returnStatus)) {
            asset.setStatus(STATUS_REPAIRING);
        } else if ("LOST".equals(returnStatus)) {
            asset.setStatus(STATUS_LOST);
        } else {
            asset.setStatus(STATUS_PENDING_SCRAP);
        }
        asset.setUpdateTime(LocalDateTime.now());
        refreshStatusName(asset);
        appendFlow(asset, "RETURN", before, asset.getStatus(), null, request.getRemark());
        return asset;
    }

    public List<AssetInfo> transferAssets(TransferOrderRequest request) {
        require(request.getAssetIds() != null && !request.getAssetIds().isEmpty(), "assetIds are required");
        Long businessId = orderIdGenerator.incrementAndGet();
        List<AssetInfo> result = new ArrayList<>();
        for (Long assetId : request.getAssetIds()) {
            AssetInfo asset = getAsset(assetId);
            require(asset.getStatus() != STATUS_SCRAPPED && asset.getStatus() != STATUS_LOST, "scrapped or lost assets cannot be transferred");
            Integer before = asset.getStatus();
            asset.setDepartmentId(pick(request.getToDepartmentId(), asset.getDepartmentId()));
            asset.setDepartmentName(pick(request.getToDepartmentName(), asset.getDepartmentName()));
            asset.setUserId(pick(request.getToUserId(), asset.getUserId()));
            asset.setUserName(pick(request.getToUserName(), asset.getUserName()));
            asset.setLocationId(pick(request.getToLocationId(), asset.getLocationId()));
            asset.setLocationName(pick(request.getToLocationName(), asset.getLocationName()));
            asset.setStatus(STATUS_IN_USE);
            asset.setUpdateTime(LocalDateTime.now());
            refreshStatusName(asset);
            appendFlow(asset, "TRANSFER", before, asset.getStatus(), businessId, request.getReason());
            result.add(asset);
        }
        return result;
    }

    public AssetRepairRecord createRepairOrder(RepairOrderRequest request) {
        AssetInfo asset = getAsset(request.getAssetId());
        require(asset.getStatus() != STATUS_SCRAPPED, "scrapped assets cannot be repaired");
        Integer before = asset.getStatus();
        asset.setStatus(STATUS_REPAIRING);
        asset.setUpdateTime(LocalDateTime.now());
        refreshStatusName(asset);

        AssetRepairRecord record = new AssetRepairRecord();
        record.setId(repairIdGenerator.incrementAndGet());
        record.setAssetId(asset.getId());
        record.setAssetCode(asset.getAssetCode());
        record.setAssetName(asset.getAssetName());
        record.setWorkOrderNo(nextOrderNo("WX"));
        record.setRepairType(valueOrDefault(request.getRepairType(), "INTERNAL"));
        record.setFaultDescription(request.getFaultDescription());
        record.setRepairDescription(request.getRepairDescription());
        record.setRepairResult(valueOrDefault(request.getRepairResult(), "PROCESSING"));
        record.setLaborCost(money(request.getLaborCost()));
        record.setMaterialCost(money(request.getMaterialCost()));
        record.setOutsourceCost(money(request.getOutsourceCost()));
        record.setTotalCost(record.getLaborCost().add(record.getMaterialCost()).add(record.getOutsourceCost()));
        record.setRepairStartTime(LocalDateTime.now());
        record.setRepairUserId(request.getRepairUserId());
        record.setRepairUserName(request.getRepairUserName());
        record.setCreateTime(LocalDateTime.now());
        repairRecords.put(record.getId(), record);
        appendFlow(asset, "REPAIR_CREATE", before, STATUS_REPAIRING, record.getId(), request.getFaultDescription());
        return record;
    }

    public AssetRepairRecord completeRepair(Long repairId, RepairOrderRequest request) {
        AssetRepairRecord record = repairRecords.get(repairId);
        require(record != null, "repair order does not exist");
        AssetInfo asset = getAsset(record.getAssetId());
        Integer before = asset.getStatus();
        String result = valueOrDefault(request.getRepairResult(), "FIXED").toUpperCase();
        record.setRepairResult(result);
        record.setRepairDescription(pick(request.getRepairDescription(), record.getRepairDescription()));
        record.setLaborCost(money(pick(request.getLaborCost(), record.getLaborCost())));
        record.setMaterialCost(money(pick(request.getMaterialCost(), record.getMaterialCost())));
        record.setOutsourceCost(money(pick(request.getOutsourceCost(), record.getOutsourceCost())));
        record.setTotalCost(record.getLaborCost().add(record.getMaterialCost()).add(record.getOutsourceCost()));
        record.setRepairEndTime(LocalDateTime.now());
        if ("FIXED".equals(result)) {
            asset.setStatus(asset.getUserId() == null ? STATUS_IDLE : STATUS_IN_USE);
        } else if ("UNREPAIRABLE".equals(result)) {
            asset.setStatus(STATUS_PENDING_SCRAP);
        } else {
            asset.setStatus(STATUS_ABNORMAL);
        }
        asset.setUpdateTime(LocalDateTime.now());
        refreshStatusName(asset);
        appendFlow(asset, "REPAIR_COMPLETE", before, asset.getStatus(), repairId, result);
        return record;
    }

    public AssetInventoryTask createInventoryTask(InventoryTaskRequest request) {
        AssetInventoryTask task = new AssetInventoryTask();
        task.setId(inventoryIdGenerator.incrementAndGet());
        task.setTaskNo(nextOrderNo("PD"));
        task.setTaskName(valueOrDefault(request.getTaskName(), "Inventory Task"));
        task.setInventoryScope(valueOrDefault(request.getInventoryScope(), "ALL"));
        task.setDepartmentId(request.getDepartmentId());
        task.setWarehouseId(request.getWarehouseId());
        task.setLocationId(request.getLocationId());
        task.setCategoryId(request.getCategoryId());
        task.setPlanStartDate(request.getPlanStartDate());
        task.setPlanEndDate(request.getPlanEndDate());
        task.setStatus(1);
        task.setCreateTime(LocalDateTime.now());
        inventoryTasks.put(task.getId(), task);

        listAssets(buildInventoryQuery(request)).getRecords().forEach(asset -> {
            AssetInventoryItem item = new AssetInventoryItem();
            item.setId(inventoryIdGenerator.incrementAndGet());
            item.setTaskId(task.getId());
            item.setAssetId(asset.getId());
            item.setAssetCode(asset.getAssetCode());
            item.setAssetName(asset.getAssetName());
            item.setSystemUserId(asset.getUserId());
            item.setSystemLocationId(asset.getLocationId());
            item.setSystemStatus(asset.getStatus());
            item.setInventoryResult("PENDING");
            inventoryItems.put(item.getId(), item);
        });
        return task;
    }

    public List<AssetInventoryTask> listInventoryTasks() {
        return inventoryTasks.values().stream()
                .sorted(Comparator.comparing(AssetInventoryTask::getId).reversed())
                .collect(Collectors.toList());
    }

    public List<AssetInventoryItem> submitInventoryItem(Long taskId, InventorySubmitRequest request) {
        AssetInventoryTask task = inventoryTasks.get(taskId);
        require(task != null, "inventory task does not exist");
        AssetInfo asset = getAsset(request.getAssetId());
        AssetInventoryItem item = inventoryItems.values().stream()
                .filter(candidate -> Objects.equals(candidate.getTaskId(), taskId) && Objects.equals(candidate.getAssetId(), asset.getId()))
                .findFirst()
                .orElseGet(() -> {
                    AssetInventoryItem created = new AssetInventoryItem();
                    created.setId(inventoryIdGenerator.incrementAndGet());
                    created.setTaskId(taskId);
                    created.setAssetId(asset.getId());
                    created.setAssetCode(asset.getAssetCode());
                    created.setAssetName(asset.getAssetName());
                    created.setSystemUserId(asset.getUserId());
                    created.setSystemLocationId(asset.getLocationId());
                    created.setSystemStatus(asset.getStatus());
                    inventoryItems.put(created.getId(), created);
                    return created;
                });
        item.setActualUserId(request.getActualUserId());
        item.setActualLocationId(request.getActualLocationId());
        item.setActualStatus(request.getActualStatus());
        item.setInventoryResult(valueOrDefault(request.getInventoryResult(), "NORMAL"));
        item.setInventoryUserId(request.getInventoryUserId());
        item.setInventoryTime(LocalDateTime.now());
        item.setRemark(request.getRemark());

        boolean completed = inventoryItems.values().stream()
                .filter(candidate -> Objects.equals(candidate.getTaskId(), taskId))
                .noneMatch(candidate -> "PENDING".equals(candidate.getInventoryResult()));
        if (completed) {
            task.setStatus(2);
        }
        return listInventoryItems(taskId);
    }

    public List<AssetInventoryItem> listInventoryItems(Long taskId) {
        return inventoryItems.values().stream()
                .filter(item -> Objects.equals(item.getTaskId(), taskId))
                .sorted(Comparator.comparing(AssetInventoryItem::getId))
                .collect(Collectors.toList());
    }

    public List<AssetDepreciationRecord> calculateDepreciation(String month) {
        String depreciationMonth = StringUtils.hasText(month) ? month : YearMonth.now().toString();
        List<AssetDepreciationRecord> generated = new ArrayList<>();
        assets.values().stream()
                .filter(asset -> !Boolean.TRUE.equals(asset.getDeleted()))
                .filter(asset -> asset.getStatus() != STATUS_SCRAPPED)
                .filter(this::categoryRequiresDepreciation)
                .forEach(asset -> {
                    boolean exists = depreciationRecords.values().stream()
                            .anyMatch(record -> Objects.equals(record.getAssetId(), asset.getId()) && depreciationMonth.equals(record.getDepreciationMonth()));
                    if (exists || asset.getUsefulLifeMonth() == null || asset.getUsefulLifeMonth() <= 0) {
                        return;
                    }
                    BigDecimal monthly = asset.getOriginalValue().subtract(asset.getResidualValue())
                            .divide(BigDecimal.valueOf(asset.getUsefulLifeMonth()), 2, RoundingMode.HALF_UP);
                    BigDecimal accumulated = asset.getAccumulatedDepreciation().add(monthly);
                    BigDecimal maxDepreciation = asset.getOriginalValue().subtract(asset.getResidualValue());
                    if (accumulated.compareTo(maxDepreciation) > 0) {
                        accumulated = maxDepreciation;
                        monthly = accumulated.subtract(asset.getAccumulatedDepreciation());
                    }
                    asset.setAccumulatedDepreciation(accumulated);
                    asset.setNetValue(asset.getOriginalValue().subtract(accumulated));
                    asset.setUpdateTime(LocalDateTime.now());

                    AssetDepreciationRecord record = new AssetDepreciationRecord();
                    record.setId(depreciationIdGenerator.incrementAndGet());
                    record.setAssetId(asset.getId());
                    record.setAssetCode(asset.getAssetCode());
                    record.setAssetName(asset.getAssetName());
                    record.setDepreciationMonth(depreciationMonth);
                    record.setOriginalValue(asset.getOriginalValue());
                    record.setResidualValue(asset.getResidualValue());
                    record.setMonthlyDepreciation(monthly);
                    record.setAccumulatedDepreciation(asset.getAccumulatedDepreciation());
                    record.setNetValue(asset.getNetValue());
                    record.setCreateTime(LocalDateTime.now());
                    depreciationRecords.put(record.getId(), record);
                    generated.add(record);
                });
        return generated;
    }

    public List<AssetDepreciationRecord> listDepreciationRecords() {
        return depreciationRecords.values().stream()
                .sorted(Comparator.comparing(AssetDepreciationRecord::getId).reversed())
                .collect(Collectors.toList());
    }

    public AssetInfo scrapAsset(ScrapOrderRequest request) {
        AssetInfo asset = getAsset(request.getAssetId());
        require(asset.getStatus() != STATUS_SCRAPPED, "asset is already scrapped");
        Integer before = asset.getStatus();
        asset.setStatus(STATUS_SCRAPPED);
        asset.setUserId(null);
        asset.setUserName(null);
        asset.setUpdateTime(LocalDateTime.now());
        refreshStatusName(asset);
        appendFlow(asset, "SCRAP", before, STATUS_SCRAPPED, orderIdGenerator.incrementAndGet(), request.getReason());
        return asset;
    }

    public List<AssetFlowRecord> listFlows(Long assetId) {
        return flows.stream()
                .filter(flow -> assetId == null || Objects.equals(flow.getAssetId(), assetId))
                .sorted(Comparator.comparing(AssetFlowRecord::getId).reversed())
                .collect(Collectors.toList());
    }

    public List<AssetUseOrder> listUseOrders() {
        return useOrders.values().stream()
                .sorted(Comparator.comparing(AssetUseOrder::getId).reversed())
                .collect(Collectors.toList());
    }

    public List<AssetRepairRecord> listRepairRecords() {
        return repairRecords.values().stream()
                .sorted(Comparator.comparing(AssetRepairRecord::getId).reversed())
                .collect(Collectors.toList());
    }

    private void seed() {
        AssetCategory laptop = seedCategory("IT-PC", "Laptop", "Fixed Asset", true, 60, "0.05", 1);
        AssetCategory gateway = seedCategory("SB-GW", "IoT Gateway", "IoT Device", true, 48, "0.03", 2);
        AssetCategory desk = seedCategory("BG-DESK", "Office Desk", "Office Asset", false, 0, "0", 3);

        CreateAssetRequest asset1 = new CreateAssetRequest();
        asset1.setAssetName("Lenovo ThinkPad T14");
        asset1.setCategoryId(laptop.getId());
        asset1.setBrand("Lenovo");
        asset1.setModel("ThinkPad T14");
        asset1.setSerialNumber("SN202605180001");
        asset1.setPurchasePrice(new BigDecimal("6500.00"));
        asset1.setDepartmentId(2001L);
        asset1.setDepartmentName("Engineering");
        asset1.setUserId(3001L);
        asset1.setUserName("Zhang San");
        asset1.setStatus(STATUS_IN_USE);
        createAsset(asset1);

        CreateAssetRequest asset2 = new CreateAssetRequest();
        asset2.setAssetName("Edge Gateway A1");
        asset2.setCategoryId(gateway.getId());
        asset2.setBrand("Industrial Gateway");
        asset2.setModel("GW-A1");
        asset2.setSerialNumber("GW202605180001");
        asset2.setPurchasePrice(new BigDecimal("3200.00"));
        asset2.setDepartmentId(2002L);
        asset2.setDepartmentName("Operations");
        asset2.setStatus(STATUS_IDLE);
        createAsset(asset2);

        CreateAssetRequest asset3 = new CreateAssetRequest();
        asset3.setAssetName("Height Adjustable Desk");
        asset3.setCategoryId(desk.getId());
        asset3.setBrand("Ergo");
        asset3.setModel("D-1600");
        asset3.setPurchasePrice(new BigDecimal("1800.00"));
        asset3.setStatus(STATUS_IDLE);
        createAsset(asset3);
    }

    private AssetCategory seedCategory(String code, String name, String type, boolean depreciable, int lifeMonth, String residualRate, int sort) {
        AssetCategory category = new AssetCategory();
        category.setCategoryCode(code);
        category.setCategoryName(name);
        category.setAssetType(type);
        category.setDepreciationRequired(depreciable);
        category.setDefaultLifeMonth(lifeMonth);
        category.setDefaultResidualRate(new BigDecimal(residualRate));
        category.setOneItemOneCode(true);
        category.setSortOrder(sort);
        return createCategory(category);
    }

    private AssetInfo getAsset(Long id) {
        AssetInfo asset = assets.get(id);
        require(asset != null && !Boolean.TRUE.equals(asset.getDeleted()), "asset does not exist");
        return asset;
    }

    private void appendFlow(AssetInfo asset, String type, Integer beforeStatus, Integer afterStatus, Long businessId, String remark) {
        AssetFlowRecord flow = new AssetFlowRecord();
        flow.setId(flowIdGenerator.incrementAndGet());
        flow.setAssetId(asset.getId());
        flow.setAssetCode(asset.getAssetCode());
        flow.setAssetName(asset.getAssetName());
        flow.setFlowType(type);
        flow.setBeforeStatus(beforeStatus);
        flow.setBeforeStatusName(statusName(beforeStatus));
        flow.setAfterStatus(afterStatus);
        flow.setAfterStatusName(statusName(afterStatus));
        flow.setBusinessId(businessId);
        flow.setBusinessNo(businessId == null ? null : String.valueOf(businessId));
        flow.setBeforeUserId(asset.getUserId());
        flow.setAfterUserId(asset.getUserId());
        flow.setBeforeDepartmentId(asset.getDepartmentId());
        flow.setAfterDepartmentId(asset.getDepartmentId());
        flow.setBeforeLocationId(asset.getLocationId());
        flow.setAfterLocationId(asset.getLocationId());
        flow.setOperatorId(1L);
        flow.setOperateTime(LocalDateTime.now());
        flow.setRemark(remark);
        flows.add(flow);
    }

    private String generateAssetCode(String categoryCode) {
        String month = YearMonth.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        String key = categoryCode + "-" + month;
        long sequence = codeSequences.computeIfAbsent(key, ignored -> new AtomicLong()).incrementAndGet();
        return "%s-%s-%06d".formatted(categoryCode, month, sequence);
    }

    private String nextOrderNo(String prefix) {
        return prefix + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + String.format("%04d", orderIdGenerator.incrementAndGet() % 10000);
    }

    private void refreshFinance(AssetInfo asset) {
        asset.setOriginalValue(money(asset.getOriginalValue()));
        asset.setResidualRate(asset.getResidualRate() == null ? BigDecimal.ZERO : asset.getResidualRate());
        asset.setResidualValue(asset.getOriginalValue().multiply(asset.getResidualRate()).setScale(2, RoundingMode.HALF_UP));
        if (asset.getAccumulatedDepreciation() == null) {
            asset.setAccumulatedDepreciation(BigDecimal.ZERO);
        }
        asset.setNetValue(asset.getOriginalValue().subtract(asset.getAccumulatedDepreciation()).max(asset.getResidualValue()));
        refreshStatusName(asset);
    }

    private void refreshStatusName(AssetInfo asset) {
        asset.setStatusName(statusName(asset.getStatus()));
    }

    private String statusName(Integer status) {
        if (status == null) {
            return "Unknown";
        }
        return switch (status) {
            case STATUS_DRAFT -> "Draft";
            case STATUS_IN_STOCK -> "In Stock";
            case STATUS_IDLE -> "Idle";
            case STATUS_IN_USE -> "In Use";
            case STATUS_TRANSFERRING -> "Transferring";
            case STATUS_REPAIRING -> "Repairing";
            case STATUS_ABNORMAL -> "Abnormal";
            case STATUS_PENDING_SCRAP -> "Pending Scrap";
            case STATUS_SCRAPPED -> "Scrapped";
            case STATUS_LOST -> "Lost";
            case STATUS_FROZEN -> "Frozen";
            default -> "Unknown";
        };
    }

    private AssetQuery buildInventoryQuery(InventoryTaskRequest request) {
        AssetQuery query = new AssetQuery();
        query.setPageNo(1);
        query.setPageSize(200);
        query.setDepartmentId(request.getDepartmentId());
        query.setWarehouseId(request.getWarehouseId());
        query.setLocationId(request.getLocationId());
        query.setCategoryId(request.getCategoryId());
        return query;
    }

    private List<StatPoint> buildValueTrend(List<AssetInfo> source) {
        Map<String, List<AssetInfo>> grouped = source.stream()
                .collect(Collectors.groupingBy(asset -> asset.getCreateTime() == null ? YearMonth.now().toString() : YearMonth.from(asset.getCreateTime()).toString(), LinkedHashMap::new, Collectors.toList()));
        return grouped.entrySet().stream().map(entry -> {
            StatPoint point = new StatPoint();
            point.setName(entry.getKey());
            point.setCount(entry.getValue().size());
            point.setAmount(sum(entry.getValue(), AssetInfo::getOriginalValue));
            return point;
        }).collect(Collectors.toList());
    }

    private List<StatPoint> groupStats(List<AssetInfo> source, Function<AssetInfo, String> classifier) {
        return source.stream()
                .collect(Collectors.groupingBy(asset -> valueOrDefault(classifier.apply(asset), "Uncategorized"), Collectors.toList()))
                .entrySet()
                .stream()
                .map(entry -> {
                    StatPoint point = new StatPoint();
                    point.setName(entry.getKey());
                    point.setCount(entry.getValue().size());
                    point.setAmount(sum(entry.getValue(), AssetInfo::getOriginalValue));
                    return point;
                })
                .sorted(Comparator.comparing(StatPoint::getCount).reversed())
                .collect(Collectors.toList());
    }

    private boolean categoryRequiresDepreciation(AssetInfo asset) {
        AssetCategory category = categories.get(asset.getCategoryId());
        return category != null && Boolean.TRUE.equals(category.getDepreciationRequired());
    }

    private boolean matchDepreciation(AssetInfo asset, Boolean required) {
        return required == null || categoryRequiresDepreciation(asset) == required;
    }

    private long countByStatus(List<AssetInfo> source, int status) {
        return source.stream().filter(asset -> asset.getStatus() == status).count();
    }

    private BigDecimal sum(List<AssetInfo> source, Function<AssetInfo, BigDecimal> extractor) {
        return source.stream().map(extractor).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private boolean contains(String value, String keyword) {
        return !StringUtils.hasText(keyword) || (value != null && value.contains(keyword));
    }

    private boolean equalsValue(Object value, Object expected) {
        return expected == null || Objects.equals(value, expected);
    }

    private BigDecimal money(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value.setScale(2, RoundingMode.HALF_UP);
    }

    private String valueOrDefault(String value, String fallback) {
        return StringUtils.hasText(value) ? value : fallback;
    }

    private <T> T pick(T value, T fallback) {
        return value == null ? fallback : value;
    }

    private void require(boolean expression, String message) {
        if (!expression) {
            throw new IllegalArgumentException(message);
        }
    }
}
