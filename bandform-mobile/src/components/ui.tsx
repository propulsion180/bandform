import React from "react";
import {
  ActivityIndicator,
  Pressable,
  ScrollView,
  StyleProp,
  Text,
  TextInput,
  TextInputProps,
  TextProps,
  TextStyle,
  View,
  ViewProps,
  ViewStyle,
} from "react-native";
import { SafeAreaView } from "react-native-safe-area-context";
import { useTheme } from "@/theme/theme";
import { Palette } from "@/theme/tokens";

/** Full-screen themed container with an optional scroll view. */
export function Screen({
  children,
  scroll,
  style,
  contentStyle,
}: {
  children: React.ReactNode;
  scroll?: boolean;
  style?: StyleProp<ViewStyle>;
  contentStyle?: StyleProp<ViewStyle>;
}) {
  const { palette, spacing } = useTheme();
  const inner = (
    <View style={[{ padding: spacing.lg, gap: spacing.md }, contentStyle]}>
      {children}
    </View>
  );
  return (
    <SafeAreaView
      style={[{ flex: 1, backgroundColor: palette.bg }, style]}
      edges={["top", "left", "right"]}
    >
      {scroll ? (
        <ScrollView
          keyboardShouldPersistTaps="handled"
          contentContainerStyle={{ flexGrow: 1 }}
        >
          {inner}
        </ScrollView>
      ) : (
        inner
      )}
    </SafeAreaView>
  );
}

type TxtVariant =
  | "display"
  | "title"
  | "heading"
  | "body"
  | "bodyStrong"
  | "muted"
  | "faint"
  | "label";

export function Txt({
  variant = "body",
  color,
  style,
  children,
  ...rest
}: {
  variant?: TxtVariant;
  color?: string;
  children: React.ReactNode;
} & TextProps) {
  const { palette, fontFamily } = useTheme();
  const map: Record<TxtVariant, TextStyle> = {
    display: {
      fontFamily: fontFamily.headingBold,
      fontSize: 30,
      color: palette.text,
    },
    title: {
      fontFamily: fontFamily.heading,
      fontSize: 22,
      color: palette.text,
    },
    heading: {
      fontFamily: fontFamily.heading,
      fontSize: 17,
      color: palette.text,
    },
    body: { fontFamily: fontFamily.body, fontSize: 15, color: palette.text },
    bodyStrong: {
      fontFamily: fontFamily.bodySemibold,
      fontSize: 15,
      color: palette.text,
    },
    muted: {
      fontFamily: fontFamily.body,
      fontSize: 14,
      color: palette.textMuted,
    },
    faint: {
      fontFamily: fontFamily.body,
      fontSize: 12,
      color: palette.textFaint,
    },
    label: {
      fontFamily: fontFamily.bodyMedium,
      fontSize: 13,
      color: palette.textMuted,
    },
  };
  return (
    <Text style={[map[variant], color ? { color } : null, style]} {...rest}>
      {children}
    </Text>
  );
}

type ButtonVariant = "primary" | "secondary" | "outline" | "text" | "danger";

export function Button({
  title,
  onPress,
  variant = "primary",
  disabled,
  loading,
  style,
}: {
  title: string;
  onPress?: () => void;
  variant?: ButtonVariant;
  disabled?: boolean;
  loading?: boolean;
  style?: StyleProp<ViewStyle>;
}) {
  const { palette, radius, fontFamily } = useTheme();
  const bg: Record<ButtonVariant, string> = {
    primary: palette.accent,
    secondary: palette.accent2,
    outline: "transparent",
    text: "transparent",
    danger: palette.danger,
  };
  const fg: Record<ButtonVariant, string> = {
    primary: palette.accentContrast,
    secondary: palette.accent2Contrast,
    outline: palette.accent,
    text: palette.accent,
    danger: "#FFFFFF",
  };
  const isDisabled = disabled || loading;
  return (
    <Pressable
      onPress={onPress}
      disabled={isDisabled}
      style={({ pressed }) => [
        {
          backgroundColor: bg[variant],
          borderRadius: radius.sm,
          borderWidth: variant === "outline" ? 1 : 0,
          borderColor: palette.accent,
          paddingVertical: variant === "text" ? 6 : 12,
          paddingHorizontal: variant === "text" ? 4 : 16,
          alignItems: "center",
          justifyContent: "center",
          opacity: isDisabled ? 0.5 : pressed ? 0.85 : 1,
        },
        style,
      ]}
    >
      {loading ? (
        <ActivityIndicator color={fg[variant]} />
      ) : (
        <Text
          style={{
            color: fg[variant],
            fontFamily: fontFamily.bodySemibold,
            fontSize: 15,
          }}
        >
          {title}
        </Text>
      )}
    </Pressable>
  );
}

export function Field({
  label,
  style,
  ...rest
}: { label?: string } & TextInputProps) {
  const { palette, radius, fontFamily, spacing } = useTheme();
  return (
    <View style={{ gap: 4 }}>
      {label ? <Txt variant="label">{label}</Txt> : null}
      <TextInput
        placeholderTextColor={palette.textFaint}
        style={[
          {
            backgroundColor: palette.surface,
            borderColor: palette.border,
            borderWidth: 1,
            borderRadius: radius.sm,
            paddingHorizontal: spacing.md,
            paddingVertical: 10,
            color: palette.text,
            fontFamily: fontFamily.body,
            fontSize: 15,
          },
          style,
        ]}
        {...rest}
      />
    </View>
  );
}

export function Card({
  children,
  style,
  onPress,
  ...rest
}: {
  children: React.ReactNode;
  onPress?: () => void;
} & ViewProps) {
  const { palette, radius, spacing } = useTheme();
  const content = (
    <View
      style={[
        {
          backgroundColor: palette.surface,
          borderColor: palette.border,
          borderWidth: 1,
          borderRadius: radius.sm,
          padding: spacing.md,
          gap: spacing.xs,
        },
        style,
      ]}
      {...rest}
    >
      {children}
    </View>
  );
  if (onPress) {
    return (
      <Pressable onPress={onPress} style={({ pressed }) => ({ opacity: pressed ? 0.85 : 1 })}>
        {content}
      </Pressable>
    );
  }
  return content;
}

type Tone = "neutral" | "accent" | "success" | "warning" | "danger";

export function Badge({ label, tone = "neutral" }: { label: string; tone?: Tone }) {
  const { palette, radius, fontFamily } = useTheme();
  const toneBg: Record<Tone, string> = {
    neutral: palette.surfaceAlt,
    accent: palette.accentMuted,
    success: palette.successMuted,
    warning: palette.warningMuted,
    danger: palette.dangerMuted,
  };
  const toneFg: Record<Tone, string> = {
    neutral: palette.textMuted,
    accent: palette.accent,
    success: palette.success,
    warning: palette.warning,
    danger: palette.danger,
  };
  return (
    <View
      style={{
        backgroundColor: toneBg[tone],
        borderRadius: radius.xs,
        paddingHorizontal: 8,
        paddingVertical: 3,
        alignSelf: "flex-start",
      }}
    >
      <Text style={{ color: toneFg[tone], fontFamily: fontFamily.bodyMedium, fontSize: 12 }}>
        {label}
      </Text>
    </View>
  );
}

export function Chip({
  label,
  onRemove,
}: {
  label: string;
  onRemove?: () => void;
}) {
  const { palette, radius, fontFamily } = useTheme();
  return (
    <View
      style={{
        flexDirection: "row",
        alignItems: "center",
        gap: 6,
        backgroundColor: palette.accentMuted,
        borderRadius: radius.xs,
        paddingHorizontal: 8,
        paddingVertical: 4,
      }}
    >
      <Text style={{ color: palette.accent, fontFamily: fontFamily.bodyMedium, fontSize: 13 }}>
        {label}
      </Text>
      {onRemove ? (
        <Pressable onPress={onRemove} hitSlop={8}>
          <Text style={{ color: palette.accent, fontSize: 14 }}>×</Text>
        </Pressable>
      ) : null}
    </View>
  );
}

export function Divider() {
  const { palette } = useTheme();
  return <View style={{ height: 1, backgroundColor: palette.border, marginVertical: 4 }} />;
}

export function SectionTitle({ children }: { children: React.ReactNode }) {
  const { spacing } = useTheme();
  return (
    <Txt variant="heading" style={{ marginTop: spacing.sm }}>
      {children}
    </Txt>
  );
}

export function Segmented<T extends string>({
  options,
  value,
  onChange,
}: {
  options: { value: T; label: string }[];
  value: T;
  onChange: (value: T) => void;
}) {
  const { palette, radius } = useTheme();
  return (
    <View
      style={{
        flexDirection: "row",
        borderWidth: 1,
        borderColor: palette.border,
        borderRadius: radius.sm,
        overflow: "hidden",
      }}
    >
      {options.map((opt, i) => {
        const active = opt.value === value;
        return (
          <Pressable
            key={opt.value}
            onPress={() => onChange(opt.value)}
            style={{
              flex: 1,
              paddingVertical: 9,
              alignItems: "center",
              backgroundColor: active ? palette.accent : palette.surface,
              borderLeftWidth: i === 0 ? 0 : 1,
              borderLeftColor: palette.border,
            }}
          >
            <Txt
              variant="label"
              color={active ? palette.accentContrast : palette.textMuted}
            >
              {opt.label}
            </Txt>
          </Pressable>
        );
      })}
    </View>
  );
}

export function EmptyState({ children }: { children: React.ReactNode }) {
  const { spacing } = useTheme();
  return (
    <View style={{ paddingVertical: spacing.lg, alignItems: "center" }}>
      <Txt variant="faint">{children}</Txt>
    </View>
  );
}

export function Loading({ label }: { label?: string }) {
  const { palette, spacing } = useTheme();
  return (
    <View style={{ flex: 1, alignItems: "center", justifyContent: "center", gap: spacing.sm, backgroundColor: palette.bg }}>
      <ActivityIndicator color={palette.accent} size="large" />
      {label ? <Txt variant="muted">{label}</Txt> : null}
    </View>
  );
}

export function ErrorText({ children }: { children: React.ReactNode }) {
  const { palette } = useTheme();
  return <Txt color={palette.danger} variant="muted">{children}</Txt>;
}

export type { Palette };
