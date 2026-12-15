import { BatteryCharging, Bike, Car } from 'lucide-react';

import { Badge } from '@/shared/components/ui/Badge';
import type { BadgeSize } from '@/shared/components/ui/Badge';
import type { StationServiceType } from '@/shared/constants/evEnums';
import { SERVICE_TYPE_LABELS } from '@/shared/constants/labels';
import { cn } from '@/shared/lib/cn';

export interface ServiceTypeChipsProps {
  serviceTypes: StationServiceType[];
  size?: BadgeSize;
  className?: string;
}

function renderServiceIcon(type: StationServiceType) {
  switch (type) {
    case 'CAR_CHARGING':
      return <Car className="h-3 w-3" aria-hidden="true" />;
    case 'MOTORBIKE_CHARGING':
      return <Bike className="h-3 w-3" aria-hidden="true" />;
    case 'BATTERY_SWAP':
      return <BatteryCharging className="h-3 w-3" aria-hidden="true" />;
  }
}

export function ServiceTypeChips({
  serviceTypes,
  size = 'sm',
  className,
}: ServiceTypeChipsProps) {
  if (serviceTypes.length === 0) {
    return null;
  }

  return (
    <div className={cn('flex flex-wrap items-center gap-1.5', className)}>
      {serviceTypes.map((serviceType) => (
        <Badge
          key={serviceType}
          tone={serviceType === 'BATTERY_SWAP' ? 'route' : 'brand'}
          size={size}
          icon={renderServiceIcon(serviceType)}
        >
          {SERVICE_TYPE_LABELS[serviceType]}
        </Badge>
      ))}
    </div>
  );
}
