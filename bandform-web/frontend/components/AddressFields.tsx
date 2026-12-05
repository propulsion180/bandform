import React from "react";
import { FIELD_MAX } from "../constants/validation";

export interface Address {
  addressLine: string;
  city: string;
  region: string;
  postcode: string;
  country: string;
}

export const EMPTY_ADDRESS: Address = { addressLine: "", city: "", region: "", postcode: "", country: "" };

/** Reads a user's saved address into form state (optional parts default to ""). */
export function addressOf(user: {
  addressLine?: string | null;
  city?: string | null;
  region?: string | null;
  postcode?: string | null;
  country?: string | null;
} | null | undefined): Address {
  return {
    addressLine: user?.addressLine ?? "",
    city: user?.city ?? "",
    region: user?.region ?? "",
    postcode: user?.postcode ?? "",
    country: user?.country ?? "",
  };
}

interface AddressFieldsProps {
  value: Address;
  onChange: (value: Address) => void;
  /** Prefix for input ids, so labels stay unique if two forms are on screen. */
  idPrefix: string;
}

/**
 * Street, city, region, postcode and country. Matching uses city, region and
 * country today; street and postcode are private and kept for precise
 * distance matching later.
 */
export default function AddressFields({ value, onChange, idPrefix }: AddressFieldsProps) {
  const field = (key: keyof Address, label: string, max: number, required = false) => (
    <div>
      <label htmlFor={`${idPrefix}-${key}`}>{label}</label>
      <input
        className="form-input"
        type="text"
        id={`${idPrefix}-${key}`}
        value={value[key]}
        onChange={(e) => onChange({ ...value, [key]: e.target.value })}
        maxLength={max}
        required={required}
      />
    </div>
  );

  return (
    <fieldset className="address-fields">
      <legend>Address</legend>
      <p className="field-hint">
        Others only see your city, region and country. Your street and postcode stay private.
      </p>
      {field("addressLine", "Street address (optional)", FIELD_MAX.addressLine)}
      {field("city", "City", FIELD_MAX.city, true)}
      {field("region", "Region, state or county (optional)", FIELD_MAX.region)}
      {field("postcode", "Postcode (optional)", FIELD_MAX.postcode)}
      {field("country", "Country", FIELD_MAX.country, true)}
    </fieldset>
  );
}
