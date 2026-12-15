import type {
  AvailabilityFreshness,
  AvailabilityState,
  ChargingCurrentType,
  DayOfWeek,
  OpeningPeriodType,
  OpeningStatus,
  RankingCriterion,
  RankingPriorityPreset,
  RouteObjective,
  ServicePriceType,
  ServiceStatus,
  StationServiceType,
  StationStatus,
  UserRole,
  UserStatus,
  VehicleProfileCode,
} from '@/shared/constants/evEnums';

export const STATION_STATUS_LABELS: Record<StationStatus, string> = {
  ACTIVE: 'Đang hoạt động',
  INACTIVE: 'Ngừng hoạt động',
  MAINTENANCE: 'Đang bảo trì',
  TEMPORARILY_CLOSED: 'Tạm đóng cửa',
  UNKNOWN: 'Chưa rõ trạng thái',
};

export const SERVICE_STATUS_LABELS: Record<ServiceStatus, string> = {
  OPERATIONAL: 'Đang vận hành',
  DEGRADED: 'Hoạt động hạn chế',
  MAINTENANCE: 'Đang bảo trì',
  OUT_OF_SERVICE: 'Ngừng phục vụ',
  UNKNOWN: 'Chưa rõ trạng thái',
};

export const OPENING_PERIOD_TYPE_LABELS: Record<OpeningPeriodType, string> = {
  TIME_RANGE: 'Theo khung giờ',
  OPEN_24_HOURS: 'Mở cửa 24/7',
  CLOSED: 'Đóng cửa',
};

export const DAY_OF_WEEK_LABELS: Record<DayOfWeek, string> = {
  MONDAY: 'Thứ 2',
  TUESDAY: 'Thứ 3',
  WEDNESDAY: 'Thứ 4',
  THURSDAY: 'Thứ 5',
  FRIDAY: 'Thứ 6',
  SATURDAY: 'Thứ 7',
  SUNDAY: 'Chủ nhật',
};

export const USER_ROLE_LABELS: Record<UserRole, string> = {
  USER: 'Thành viên',
  ADMIN: 'Quản trị viên',
};

export const USER_STATUS_LABELS: Record<UserStatus, string> = {
  ACTIVE: 'Đang hoạt động',
  LOCKED: 'Đã khóa',
};

export const SERVICE_TYPE_LABELS: Record<StationServiceType, string> = {
  CAR_CHARGING: 'Sạc ô tô',
  MOTORBIKE_CHARGING: 'Sạc xe máy',
  BATTERY_SWAP: 'Đổi pin',
};

export const CURRENT_TYPE_LABELS: Record<ChargingCurrentType, string> = {
  AC: 'AC (Sạc thường)',
  DC: 'DC (Sạc nhanh)',
  UNKNOWN: 'Chưa rõ dòng điện',
};

export const PRICE_TYPE_LABELS: Record<ServicePriceType, string> = {
  PER_KWH: 'đ/kWh',
  PER_MINUTE: 'đ/phút',
  PER_SESSION: 'đ/lượt',
  PER_SWAP: 'đ/lần đổi pin',
  IDLE_FEE: 'đ/phút chờ',
};

export const OPENING_STATUS_LABELS: Record<OpeningStatus, string> = {
  OPEN: 'Đang mở cửa',
  CLOSED: 'Đã đóng cửa',
  UNKNOWN: 'Chưa rõ giờ mở',
};

export const AVAILABILITY_STATE_LABELS: Record<AvailabilityState, string> = {
  AVAILABLE: 'Còn chỗ trống',
  FULL: 'Hết chỗ trống',
  UNAVAILABLE: 'Không khả dụng',
  UNKNOWN: 'Chưa có dữ liệu trực tiếp',
};

export const AVAILABILITY_FRESHNESS_LABELS: Record<AvailabilityFreshness, string> = {
  FRESH: 'Cập nhật mới',
  STALE: 'Dữ liệu cũ',
  UNKNOWN: 'Chưa ghi nhận',
};

export const VEHICLE_PROFILE_LABELS: Record<VehicleProfileCode, string> = {
  CAR: 'Ô tô điện',
  MOTORCYCLE: 'Xe máy điện',
};

export const ROUTE_OBJECTIVE_LABELS: Record<RouteObjective, string> = {
  FASTEST: 'Nhanh nhất',
  SHORTEST: 'Ngắn nhất',
};

export const PRIORITY_PRESET_LABELS: Record<RankingPriorityPreset, string> = {
  BALANCED: 'Cân bằng',
  NEAREST: 'Gần nhất',
  FASTEST_ARRIVAL: 'Đến nhanh nhất',
  CHEAPEST: 'Giá rẻ nhất',
  HIGHEST_POWER: 'Sạc mạnh nhất',
  MOST_AVAILABLE: 'Nhiều chỗ trống',
  CUSTOM: 'Tùy chỉnh trọng số',
};

export const RANKING_CRITERION_LABELS: Record<RankingCriterion, string> = {
  DISTANCE: 'Khoảng cách',
  TRAVEL_TIME: 'Thời gian di chuyển',
  PRICE: 'Mức giá',
  POWER: 'Công suất sạc',
  AVAILABILITY: 'Chỗ trống / Pin sẵn',
};

export const ERROR_CODE_FALLBACK_MESSAGES: Record<string, string> = {
  INVALID_REQUEST: 'Thông tin gửi lên chưa hợp lệ. Vui lòng kiểm tra lại các trường đánh dấu.',
  AUTH_REQUIRED: 'Phiên đăng nhập đã hết hạn hoặc bạn chưa đăng nhập. Vui lòng đăng nhập lại.',
  UNAUTHORIZED: 'Thông tin xác thực không hợp lệ hoặc phiên đã hết hạn.',
  FORBIDDEN: 'Bạn không có quyền thực hiện thao tác này.',
  INVALID_CREDENTIALS: 'Email hoặc mật khẩu chưa chính xác.',
  EMAIL_ALREADY_EXISTS: 'Email này đã được đăng ký tài khoản.',
  ACCOUNT_LOCKED: 'Tài khoản hiện đang bị khóa. Vui lòng liên hệ quản trị viên.',
  INVALID_REFRESH_TOKEN: 'Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.',
  INVALID_CURRENT_PASSWORD: 'Mật khẩu hiện tại chưa chính xác.',
  SELF_OPERATION_NOT_ALLOWED: 'Bạn không thể tự thay đổi quyền hoặc khóa chính tài khoản của mình.',
  STATION_NOT_FOUND: 'Không tìm thấy trạm sạc yêu cầu.',
  ROUTE_NOT_FOUND: 'Không tìm thấy tuyến đường phù hợp hoặc tọa độ nằm ngoài vùng phủ bản đồ Hà Nội.',
  NO_SUITABLE_STATION_FOUND:
    'Không tìm thấy trạm phù hợp bộ lọc trong bán kính hiện tại. Hãy thử mở rộng bán kính hoặc bỏ bớt điều kiện lọc.',
  UNREACHABLE_WITH_BATTERY:
    'Mức pin hiện tại không đủ để di chuyển tới trạm sạc phù hợp hoặc hoàn thành hành trình trong số lần dừng đã chọn.',
  SERVICE_UNAVAILABLE: 'Hệ thống dữ liệu tạm thời gián đoạn. Vui lòng thử lại sau ít phút.',
  NETWORK_ERROR: 'Không thể kết nối tới máy chủ EVRoute. Vui lòng kiểm tra kết nối mạng và thử lại.',
  INTERNAL_ERROR: 'Máy chủ gặp lỗi ngoài dự kiến. Vui lòng thử lại sau.',
};
