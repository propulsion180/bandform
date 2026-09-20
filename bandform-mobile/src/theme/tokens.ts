// "Analog warmth" palette, ported from the web app's OKLCH tokens
// (bandform-web/frontend/styles/theme.scss) via the sRGB hex values already
// derived for the Android client. Light = warm cream/paper, dark =
// espresso/walnut; amber is the primary action color, brick-red the secondary.

export interface Palette {
  bg: string;
  surface: string;
  surfaceAlt: string;
  border: string;
  text: string;
  textMuted: string;
  textFaint: string;
  accent: string;
  accentHover: string;
  accentMuted: string;
  accentContrast: string;
  accent2: string;
  accent2Muted: string;
  accent2Contrast: string;
  success: string;
  successMuted: string;
  warning: string;
  warningMuted: string;
  danger: string;
  dangerMuted: string;
}

export const lightPalette: Palette = {
  bg: "#F5EEE0",
  surface: "#FBF8F0",
  surfaceAlt: "#E9E0CE",
  border: "#D3C5AE",
  text: "#261D16",
  textMuted: "#5A4D42",
  textFaint: "#84786B",
  accent: "#9B4805",
  accentHover: "#7B3702",
  accentMuted: "#FDDDC9",
  accentContrast: "#FFFFFF",
  accent2: "#893828",
  accent2Muted: "#FDDCD5",
  accent2Contrast: "#FFFFFF",
  success: "#4F6F28",
  successMuted: "#DAECCA",
  warning: "#97660D",
  warningMuted: "#FDE4C2",
  danger: "#AD0F33",
  dangerMuted: "#FBDCDC",
};

export const darkPalette: Palette = {
  bg: "#17100B",
  surface: "#291F19",
  surfaceAlt: "#3E332A",
  border: "#625245",
  text: "#EDE7DB",
  textMuted: "#C0BAAE",
  textFaint: "#958E85",
  accent: "#F18426",
  accentHover: "#CC6C13",
  accentMuted: "#44250C",
  accentContrast: "#140B06",
  accent2: "#D16A54",
  accent2Muted: "#411D15",
  accent2Contrast: "#130806",
  success: "#91C456",
  successMuted: "#1D2C0C",
  warning: "#FDBA2F",
  warningMuted: "#372503",
  danger: "#F44F62",
  dangerMuted: "#411116",
};

// Squared corners everywhere, matching the web app's ~2px radius tokens.
export const radius = { xs: 2, sm: 4, md: 6, lg: 8 } as const;

export const spacing = { xs: 4, sm: 8, md: 12, lg: 16, xl: 24 } as const;

export const fontFamily = {
  // Loaded via @expo-google-fonts in the root layout; falls back to system.
  body: "Inter_400Regular",
  bodyMedium: "Inter_500Medium",
  bodySemibold: "Inter_600SemiBold",
  heading: "SpaceGrotesk_600SemiBold",
  headingBold: "SpaceGrotesk_700Bold",
} as const;
