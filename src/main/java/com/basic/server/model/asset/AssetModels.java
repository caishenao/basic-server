package com.basic.server.model.asset;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class AssetModels {
    private AssetModels() {
    }

    @Data
    public static class PageResult<T> {
        private long total;
        private List<T> records = new ArrayList<>();
    }

    @Data
    public static class AssetCategory {
        private Long id;
        private Long parentId;
        private String categoryCode;
        private String categoryName;
        private String assetType;
        private Boolean depreciationRequired = false;
        private Integer defaultLifeMonth;
        private BigDecimal defaultResidualRate = BigDecimal.ZERO;
        private Boolean oneItemOneCode = true;
        private Integer sortOrder = 0;
        private Integer status = 1;
        private LocalDateTime createTime;
        private LocalDateTime updateTime;
    }

    @Data
    public static class AssetInfo {
        private Long id;
        private String assetCode;
        private String assetName;
        private Long categoryId;
        private String categoryName;
        private String brand;
        private String model;
        private String serialNumber;
        private String assetType;
        private String sourceType;
        private LocalDate purchaseDate;
        private BigDecimal purchasePrice = BigDecimal.ZERO;
        private BigDecimal originalValue = BigDecimal.ZERO;
        private BigDecimal residualRate = BigDecimal.ZERO;
        private BigDecimal residualValue = BigDecimal.ZERO;
        private Integer usefulLifeMonth = 0;
        private BigDecimal accumulatedDepreciation = BigDecimal.ZERO;
        private BigDecimal netValue = BigDecimal.ZERO;
        private Long warehouseId;
        private String warehouseName;
        private Long locationId;
        private String locationName;
        private Long departmentId;
        private String departmentName;
        private Long userId;
        private String userName;
        private Long responsibleUserId;
        private String responsibleUserName;
        private Integer status;
        private String statusName;
        private String qrCode;
        private String remark;
        private Long createBy;
        private LocalDateTime createTime;
        private Long updateBy;
        private LocalDateTime updateTime;
        private Boolean deleted = false;
    }

    @Data
    public static class AssetFlowRecord {
        private Long id;
        private Long assetId;
        private String assetCode;
        private String assetName;
        private String flowType;
        private Integer beforeStatus;
        private String beforeStatusName;
        private Integer afterStatus;
        private String afterStatusName;
        private Long beforeUserId;
        private Long afterUserId;
        private Long beforeDepartmentId;
        private Long afterDepartmentId;
        private Long beforeLocationId;
        private Long afterLocationId;
        private Long businessId;
        private String businessNo;
        private Long operatorId;
        private LocalDateTime operateTime;
        private String remark;
    }

    @Data
    public static class AssetUseOrder {
        private Long id;
        private String orderNo;
        private Long applicantId;
        private String applicantName;
        private Long departmentId;
        private String departmentName;
        private String useReason;
        private LocalDate expectedReturnDate;
        private List<Long> assetIds = new ArrayList<>();
        private Integer status;
        private Integer approveStatus;
        private LocalDateTime createTime;
        private LocalDateTime updateTime;
    }

    @Data
    public static class AssetRepairRecord {
        private Long id;
        private Long assetId;
        private String assetCode;
        private String assetName;
        private String workOrderNo;
        private String repairType;
        private String faultDescription;
        private String repairDescription;
        private String repairResult;
        private BigDecimal laborCost = BigDecimal.ZERO;
        private BigDecimal materialCost = BigDecimal.ZERO;
        private BigDecimal outsourceCost = BigDecimal.ZERO;
        private BigDecimal totalCost = BigDecimal.ZERO;
        private LocalDateTime repairStartTime;
        private LocalDateTime repairEndTime;
        private Long repairUserId;
        private String repairUserName;
        private LocalDateTime createTime;
    }

    @Data
    public static class AssetInventoryTask {
        private Long id;
        private String taskNo;
        private String taskName;
        private String inventoryScope;
        private Long departmentId;
        private Long warehouseId;
        private Long locationId;
        private Long categoryId;
        private LocalDate planStartDate;
        private LocalDate planEndDate;
        private Integer status;
        private Long createUserId;
        private LocalDateTime createTime;
    }

    @Data
    public static class AssetInventoryItem {
        private Long id;
        private Long taskId;
        private Long assetId;
        private String assetCode;
        private String assetName;
        private Long systemUserId;
        private Long actualUserId;
        private Long systemLocationId;
        private Long actualLocationId;
        private Integer systemStatus;
        private Integer actualStatus;
        private String inventoryResult;
        private LocalDateTime inventoryTime;
        private Long inventoryUserId;
        private String remark;
    }

    @Data
    public static class AssetDepreciationRecord {
        private Long id;
        private Long assetId;
        private String assetCode;
        private String assetName;
        private String depreciationMonth;
        private BigDecimal originalValue = BigDecimal.ZERO;
        private BigDecimal residualValue = BigDecimal.ZERO;
        private BigDecimal monthlyDepreciation = BigDecimal.ZERO;
        private BigDecimal accumulatedDepreciation = BigDecimal.ZERO;
        private BigDecimal netValue = BigDecimal.ZERO;
        private String depreciationMethod = "STRAIGHT_LINE";
        private LocalDateTime createTime;
    }

    @Data
    public static class AssetDashboard {
        private long totalAssets;
        private BigDecimal originalValue = BigDecimal.ZERO;
        private BigDecimal netValue = BigDecimal.ZERO;
        private long inUseAssets;
        private long idleAssets;
        private long repairingAssets;
        private long pendingScrapAssets;
        private long monthNewAssets;
        private long monthScrapAssets;
        private List<StatPoint> statusStats = new ArrayList<>();
        private List<StatPoint> categoryStats = new ArrayList<>();
        private List<StatPoint> departmentStats = new ArrayList<>();
        private List<StatPoint> valueTrend = new ArrayList<>();
    }

    @Data
    public static class StatPoint {
        private String name;
        private long count;
        private BigDecimal amount = BigDecimal.ZERO;
    }

    @Data
    public static class AssetQuery {
        private String assetCode;
        private String assetName;
        private Long categoryId;
        private Integer status;
        private Long departmentId;
        private Long userId;
        private Long warehouseId;
        private Long locationId;
        private Boolean depreciationRequired;
        private Integer pageNo = 1;
        private Integer pageSize = 20;
    }

    @Data
    public static class CreateAssetRequest {
        private String assetName;
        private Long categoryId;
        private String brand;
        private String model;
        private String serialNumber;
        private String assetType;
        private String sourceType;
        private LocalDate purchaseDate;
        private BigDecimal purchasePrice;
        private BigDecimal originalValue;
        private BigDecimal residualRate;
        private Integer usefulLifeMonth;
        private Long warehouseId;
        private String warehouseName;
        private Long locationId;
        private String locationName;
        private Long departmentId;
        private String departmentName;
        private Long userId;
        private String userName;
        private Long responsibleUserId;
        private String responsibleUserName;
        private Integer status;
        private String remark;
    }

    @Data
    public static class UseOrderRequest {
        private Long applicantId;
        private String applicantName;
        private Long departmentId;
        private String departmentName;
        private String useReason;
        private LocalDate expectedReturnDate;
        private List<Long> assetIds = new ArrayList<>();
        private Long locationId;
        private String locationName;
    }

    @Data
    public static class ReturnAssetRequest {
        private Long assetId;
        private Long returnUserId;
        private String returnStatus;
        private String remark;
    }

    @Data
    public static class TransferOrderRequest {
        private List<Long> assetIds = new ArrayList<>();
        private Long fromDepartmentId;
        private Long toDepartmentId;
        private String toDepartmentName;
        private Long fromUserId;
        private Long toUserId;
        private String toUserName;
        private Long toLocationId;
        private String toLocationName;
        private String reason;
    }

    @Data
    public static class RepairOrderRequest {
        private Long assetId;
        private String faultDescription;
        private String repairType;
        private Long repairUserId;
        private String repairUserName;
        private String repairDescription;
        private String repairResult;
        private BigDecimal laborCost;
        private BigDecimal materialCost;
        private BigDecimal outsourceCost;
    }

    @Data
    public static class InventoryTaskRequest {
        private String taskName;
        private String inventoryScope;
        private Long departmentId;
        private Long warehouseId;
        private Long locationId;
        private Long categoryId;
        private LocalDate planStartDate;
        private LocalDate planEndDate;
    }

    @Data
    public static class InventorySubmitRequest {
        private Long assetId;
        private Long actualUserId;
        private Long actualLocationId;
        private Integer actualStatus;
        private String inventoryResult;
        private Long inventoryUserId;
        private String remark;
    }

    @Data
    public static class ScrapOrderRequest {
        private Long assetId;
        private String reason;
        private String disposalMethod;
        private BigDecimal disposalAmount;
        private String remark;
    }
}
