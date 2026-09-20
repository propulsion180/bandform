import { useColorScheme } from "react-native";
import {
  darkPalette,
  fontFamily,
  lightPalette,
  Palette,
  radius,
  spacing,
} from "./tokens";

export interface Theme {
  scheme: "light" | "dark";
  palette: Palette;
  radius: typeof radius;
  spacing: typeof spacing;
  fontFamily: typeof fontFamily;
}

export function useTheme(): Theme {
  const scheme = useColorScheme() === "dark" ? "dark" : "light";
  return {
    scheme,
    palette: scheme === "dark" ? darkPalette : lightPalette,
    radius,
    spacing,
    fontFamily,
  };
}
