package com.evroute.charging.presentation.rest.mapper;

import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.common.model.PageResult;
import com.evroute.charging.domain.model.entity.BatterySwapCapability;
import com.evroute.charging.domain.model.entity.ChargingCapability;
import com.evroute.charging.domain.model.entity.ServicePrice;
import com.evroute.charging.domain.model.entity.StationService;
import com.evroute.charging.domain.model.projection.AdministrativeAreaSummary;
import com.evroute.charging.domain.model.projection.BookableCapabilitySnapshot;
import com.evroute.charging.domain.model.projection.ConnectorTypeSummary;
import com.evroute.charging.domain.model.projection.NearbyStationSummary;
import com.evroute.charging.domain.model.projection.OperatorSummary;
import com.evroute.charging.domain.model.projection.PriceSummary;
import com.evroute.charging.domain.model.projection.StationBookingSnapshot;
import com.evroute.charging.domain.model.projection.StationDetail;
import com.evroute.charging.domain.model.projection.StationMapPin;
import com.evroute.charging.domain.model.projection.StationMapPinResult;
import com.evroute.charging.domain.model.projection.StationSummary;
import com.evroute.charging.domain.model.projection.availability.BatterySwapAvailabilityItem;
import com.evroute.charging.domain.model.projection.availability.ChargingAvailabilityItem;
import com.evroute.charging.domain.model.projection.availability.StationAvailability;
import com.evroute.charging.domain.model.projection.availability.StationServiceAvailability;
import com.evroute.charging.domain.model.valueobject.DailyOpeningHours;
import com.evroute.charging.domain.model.valueobject.Money;
import com.evroute.charging.domain.model.valueobject.OpeningPeriod;
import com.evroute.charging.presentation.rest.dto.response.AdministrativeAreaSummaryResponse;
import com.evroute.charging.presentation.rest.dto.response.BookableCapabilitySnapshotResponse;
import com.evroute.charging.presentation.rest.dto.response.ChargingAvailabilityItemResponse;
import com.evroute.charging.presentation.rest.dto.response.ChargingCapabilityResponse;
import com.evroute.charging.presentation.rest.dto.response.ConnectorTypeSummaryResponse;
import com.evroute.charging.presentation.rest.dto.response.DailyOpeningHoursResponse;
import com.evroute.charging.presentation.rest.dto.response.GeoPointResponse;
import com.evroute.charging.presentation.rest.dto.response.MoneyResponse;
import com.evroute.charging.presentation.rest.dto.response.NearbyStationResponse;
import com.evroute.charging.presentation.rest.dto.response.NearbyStationSummaryResponse;
import com.evroute.charging.presentation.rest.dto.response.OpeningPeriodResponse;
import com.evroute.charging.presentation.rest.dto.response.OperatorSummaryResponse;
import com.evroute.charging.presentation.rest.dto.response.PageMetadataResponse;
import com.evroute.charging.presentation.rest.dto.response.PriceSummaryResponse;
import com.evroute.charging.presentation.rest.dto.response.ServiceAvailabilityResponse;
import com.evroute.charging.presentation.rest.dto.response.ServicePriceResponse;
import com.evroute.charging.presentation.rest.dto.response.StationAvailabilityResponse;
import com.evroute.charging.presentation.rest.dto.response.StationBookingSnapshotResponse;
import com.evroute.charging.presentation.rest.dto.response.StationDetailResponse;
import com.evroute.charging.presentation.rest.dto.response.StationMapPinItemResponse;
import com.evroute.charging.presentation.rest.dto.response.StationMapPinResponse;
import com.evroute.charging.presentation.rest.dto.response.StationSearchResponse;
import com.evroute.charging.presentation.rest.dto.response.StationServiceResponse;
import com.evroute.charging.presentation.rest.dto.response.StationSummaryResponse;
import com.evroute.charging.presentation.rest.dto.response.SwapAvailabilityItemResponse;
import com.evroute.charging.presentation.rest.dto.response.SwapCapabilityResponse;
import org.springframework.stereotype.Component;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Component
public class StationRestMapper {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    public StationSearchResponse toStationSearchResponse(PageResult<StationSummary> pageResult) {
        List<StationSummaryResponse> items = pageResult.items().stream()
                .map(this::toStationSummaryResponse)
                .toList();

        return new StationSearchResponse(items, PageMetadataResponse.from(pageResult.page()));
    }

    public StationSummaryResponse toStationSummaryResponse(StationSummary summary) {
        return new StationSummaryResponse(
                summary.id(),
                summary.name(),
                summary.address(),
                GeoPointResponse.from(summary.location()),
                toAreaSummaryResponse(summary.administrativeArea()),
                summary.timezone(),
                summary.status(),
                summary.bookable(),
                summary.serviceTypes(),
                toOperatorSummaryResponses(summary.operators()),
                toConnectorSummaryResponses(summary.connectorTypes()),
                summary.maximumPowerKw(),
                summary.openingStatus(),
                toPriceSummaryResponses(summary.referencePrices()),
                summary.phoneNumber(),
                summary.imageUrl(),
                summary.lastVerifiedAt(),
                summary.updatedAt()
        );
    }

    public StationMapPinResponse toStationMapPinResponse(StationMapPinResult result) {
        List<StationMapPinItemResponse> items = result.items().stream()
                .map(StationRestMapper::toStationMapPinItemResponse)
                .toList();

        return new StationMapPinResponse(items, result.totalElements(), result.truncated());
    }

    public NearbyStationResponse toNearbyStationResponse(
            GeoPoint origin,
            int radiusMeters,
            PageResult<NearbyStationSummary> pageResult
    ) {
        List<NearbyStationSummaryResponse> items = pageResult.items().stream()
                .map(this::toNearbyStationSummaryResponse)
                .toList();

        return new NearbyStationResponse(
                GeoPointResponse.from(origin),
                radiusMeters,
                items,
                PageMetadataResponse.from(pageResult.page())
        );
    }

    public StationDetailResponse toStationDetailResponse(StationDetail detail) {
        StationSummary summary = detail.summary();

        return new StationDetailResponse(
                summary.id(),
                summary.name(),
                summary.address(),
                GeoPointResponse.from(summary.location()),
                toAreaSummaryResponse(summary.administrativeArea()),
                summary.timezone(),
                summary.status(),
                summary.bookable(),
                summary.serviceTypes(),
                toOperatorSummaryResponses(summary.operators()),
                toConnectorSummaryResponses(summary.connectorTypes()),
                summary.maximumPowerKw(),
                summary.openingStatus(),
                toPriceSummaryResponses(summary.referencePrices()),
                summary.phoneNumber(),
                summary.imageUrl(),
                summary.lastVerifiedAt(),
                summary.updatedAt(),
                detail.openingHoursKnown(),
                toDailyOpeningHoursResponses(detail.openingHours()),
                toStationServiceResponses(detail.services()),
                detail.createdAt()
        );
    }

    public StationAvailabilityResponse toStationAvailabilityResponse(StationAvailability availability) {
        List<ServiceAvailabilityResponse> services = availability.services().stream()
                .map(StationRestMapper::toServiceAvailabilityResponse)
                .toList();

        return new StationAvailabilityResponse(
                availability.stationId(),
                availability.stationStatus(),
                availability.state(),
                services,
                availability.generatedAt()
        );
    }

    public StationBookingSnapshotResponse toStationBookingSnapshotResponse(StationBookingSnapshot snapshot) {
        List<BookableCapabilitySnapshotResponse> capabilities = snapshot.capabilities().stream()
                .map(StationRestMapper::toBookableCapabilitySnapshotResponse)
                .toList();

        return new StationBookingSnapshotResponse(
                snapshot.stationId(),
                snapshot.name(),
                snapshot.address(),
                snapshot.status(),
                snapshot.bookable(),
                snapshot.timezone(),
                capabilities
        );
    }

    private static BookableCapabilitySnapshotResponse toBookableCapabilitySnapshotResponse(
            BookableCapabilitySnapshot item
    ) {
        return new BookableCapabilitySnapshotResponse(
                item.capabilityId(),
                item.serviceId(),
                item.serviceType(),
                item.serviceStatus(),
                item.connectorTypeCode(),
                item.currentType(),
                item.maxPowerKw(),
                item.compatibleBatteryType(),
                item.totalCount(),
                item.operationalCount(),
                item.availableCount(),
                item.referencePriceType(),
                item.referencePriceAmount(),
                item.referencePriceCurrency()
        );
    }

    private NearbyStationSummaryResponse toNearbyStationSummaryResponse(NearbyStationSummary nearby) {
        StationSummary summary = nearby.station();

        return new NearbyStationSummaryResponse(
                summary.id(),
                summary.name(),
                summary.address(),
                GeoPointResponse.from(summary.location()),
                toAreaSummaryResponse(summary.administrativeArea()),
                summary.timezone(),
                summary.status(),
                summary.bookable(),
                summary.serviceTypes(),
                toOperatorSummaryResponses(summary.operators()),
                toConnectorSummaryResponses(summary.connectorTypes()),
                summary.maximumPowerKw(),
                summary.openingStatus(),
                toPriceSummaryResponses(summary.referencePrices()),
                summary.phoneNumber(),
                summary.imageUrl(),
                summary.lastVerifiedAt(),
                summary.updatedAt(),
                nearby.distanceMeters()
        );
    }

    private static StationMapPinItemResponse toStationMapPinItemResponse(StationMapPin pin) {
        return new StationMapPinItemResponse(
                pin.id(),
                pin.name(),
                GeoPointResponse.from(pin.location()),
                pin.status(),
                pin.bookable(),
                pin.serviceTypes(),
                pin.maximumPowerKw(),
                pin.openingStatus()
        );
    }

    protected AdministrativeAreaSummaryResponse toAreaSummaryResponse(AdministrativeAreaSummary area) {
        if (area == null) {
            return null;
        }

        return new AdministrativeAreaSummaryResponse(
                area.id(),
                area.code(),
                area.name(),
                area.cityName(),
                area.areaType()
        );
    }

    protected List<OperatorSummaryResponse> toOperatorSummaryResponses(List<OperatorSummary> operators) {
        return operators.stream()
                .map(op -> new OperatorSummaryResponse(op.id(), op.name()))
                .toList();
    }

    protected List<ConnectorTypeSummaryResponse> toConnectorSummaryResponses(List<ConnectorTypeSummary> connectors) {
        return connectors.stream()
                .map(StationRestMapper::toConnectorSummaryResponse)
                .toList();
    }

    protected List<PriceSummaryResponse> toPriceSummaryResponses(List<PriceSummary> prices) {
        return prices.stream()
                .map(price -> new PriceSummaryResponse(price.priceType(), toMoneyResponse(price.money())))
                .toList();
    }

    private static ConnectorTypeSummaryResponse toConnectorSummaryResponse(ConnectorTypeSummary connector) {
        if (connector == null) {
            return null;
        }

        return new ConnectorTypeSummaryResponse(connector.code(), connector.displayName());
    }

    private static MoneyResponse toMoneyResponse(Money money) {
        return new MoneyResponse(money.amount(), money.currency());
    }

    private static List<DailyOpeningHoursResponse> toDailyOpeningHoursResponses(List<DailyOpeningHours> hours) {
        return hours.stream()
                .map(daily -> new DailyOpeningHoursResponse(
                        daily.dayOfWeek(),
                        daily.periods().stream()
                                .map(StationRestMapper::toOpeningPeriodResponse)
                                .toList()
                ))
                .toList();
    }

    private static OpeningPeriodResponse toOpeningPeriodResponse(OpeningPeriod period) {
        return new OpeningPeriodResponse(
                period.periodNumber(),
                period.type(),
                formatTime(period.opensAt()),
                formatTime(period.closesAt())
        );
    }

    private static List<StationServiceResponse> toStationServiceResponses(List<StationService> services) {
        return services.stream()
                .map(service -> new StationServiceResponse(
                        service.id(),
                        new OperatorSummaryResponse(service.operator().id(), service.operator().name()),
                        service.serviceType(),
                        service.status(),
                        service.statusUpdatedAt(),
                        service.chargingCapabilities().stream()
                                .map(StationRestMapper::toChargingCapabilityResponse)
                                .toList(),
                        service.batterySwapCapabilities().stream()
                                .map(StationRestMapper::toSwapCapabilityResponse)
                                .toList(),
                        service.prices().stream()
                                .map(StationRestMapper::toServicePriceResponse)
                                .toList(),
                        service.createdAt(),
                        service.updatedAt()
                ))
                .toList();
    }

    private static ChargingCapabilityResponse toChargingCapabilityResponse(ChargingCapability cap) {
        return new ChargingCapabilityResponse(
                cap.id(),
                toConnectorSummaryResponse(cap.connectorType()),
                cap.currentType(),
                cap.maxPowerKw(),
                cap.totalChargerCount(),
                cap.operationalChargerCount(),
                cap.totalPortCount(),
                cap.operationalPortCount(),
                cap.availablePortCount(),
                cap.availabilityState(),
                cap.availabilityFreshness(),
                cap.availabilityObservedAt(),
                cap.createdAt(),
                cap.updatedAt()
        );
    }

    private static SwapCapabilityResponse toSwapCapabilityResponse(BatterySwapCapability cap) {
        return new SwapCapabilityResponse(
                cap.id(),
                cap.compatibleBatteryType(),
                cap.batteryCapacityKwh(),
                cap.totalCabinetCount(),
                cap.operationalCabinetCount(),
                cap.totalSlotCount(),
                cap.operationalSlotCount(),
                cap.readyBatteryCount(),
                cap.availabilityState(),
                cap.availabilityFreshness(),
                cap.availabilityObservedAt(),
                cap.createdAt(),
                cap.updatedAt()
        );
    }

    private static ServicePriceResponse toServicePriceResponse(ServicePrice price) {
        return new ServicePriceResponse(
                price.id(),
                price.priceType(),
                toMoneyResponse(price.money()),
                formatTime(price.startTime()),
                formatTime(price.endTime()),
                price.description(),
                price.updatedAt()
        );
    }

    private static ServiceAvailabilityResponse toServiceAvailabilityResponse(StationServiceAvailability service) {
        List<ChargingAvailabilityItemResponse> charging = service.charging().stream()
                .map(StationRestMapper::toChargingAvailabilityItemResponse)
                .toList();
        List<SwapAvailabilityItemResponse> batterySwap = service.batterySwap().stream()
                .map(StationRestMapper::toSwapAvailabilityItemResponse)
                .toList();

        return new ServiceAvailabilityResponse(
                service.serviceId(),
                service.serviceType(),
                service.serviceStatus(),
                service.state(),
                charging,
                batterySwap
        );
    }

    private static ChargingAvailabilityItemResponse toChargingAvailabilityItemResponse(ChargingAvailabilityItem item) {
        return new ChargingAvailabilityItemResponse(
                item.capabilityId(),
                item.connectorTypeCode(),
                item.maxPowerKw(),
                item.operationalPortCount(),
                item.availablePortCount(),
                item.state(),
                item.freshness(),
                item.observedAt()
        );
    }

    private static SwapAvailabilityItemResponse toSwapAvailabilityItemResponse(BatterySwapAvailabilityItem item) {
        return new SwapAvailabilityItemResponse(
                item.capabilityId(),
                item.compatibleBatteryType(),
                item.operationalSlotCount(),
                item.readyBatteryCount(),
                item.state(),
                item.freshness(),
                item.observedAt()
        );
    }

    private static String formatTime(LocalTime time) {
        return time != null ? time.format(TIME_FORMATTER) : null;
    }
}
