import React, { useState } from "react";
import { NativeSyntheticEvent, TextInput, TextInputKeyPressEventData, View } from "react-native";
import { useTheme } from "@/theme/theme";
import { Chip, Txt } from "./ui";

interface TagInputProps {
  label: string;
  values: string[];
  onChange: (values: string[]) => void;
  placeholder?: string;
}

// Ported from bandform-web/frontend/components/TagInput.tsx: type + Enter (or
// comma) commits a chip; Backspace on an empty field removes the last; blur
// commits the current draft.
export default function TagInput({ label, values, onChange, placeholder }: TagInputProps) {
  const { palette, radius, fontFamily, spacing } = useTheme();
  const [draft, setDraft] = useState("");

  const addTag = () => {
    const tag = draft.trim().replace(/,$/, "").trim();
    if (tag && !values.includes(tag)) {
      onChange([...values, tag]);
    }
    setDraft("");
  };

  const removeTag = (tag: string) => onChange(values.filter((v) => v !== tag));

  const onKeyPress = (e: NativeSyntheticEvent<TextInputKeyPressEventData>) => {
    if (e.nativeEvent.key === "Backspace" && draft === "" && values.length > 0) {
      removeTag(values[values.length - 1]);
    }
  };

  const onChangeText = (text: string) => {
    // Commit on comma, matching the web behavior.
    if (text.endsWith(",")) {
      const tag = text.slice(0, -1).trim();
      if (tag && !values.includes(tag)) onChange([...values, tag]);
      setDraft("");
    } else {
      setDraft(text);
    }
  };

  return (
    <View style={{ gap: 6 }}>
      <Txt variant="label">{label}</Txt>
      {values.length > 0 ? (
        <View style={{ flexDirection: "row", flexWrap: "wrap", gap: spacing.xs }}>
          {values.map((tag) => (
            <Chip key={tag} label={tag} onRemove={() => removeTag(tag)} />
          ))}
        </View>
      ) : null}
      <TextInput
        value={draft}
        placeholder={placeholder}
        placeholderTextColor={palette.textFaint}
        onChangeText={onChangeText}
        onKeyPress={onKeyPress}
        onSubmitEditing={addTag}
        onBlur={addTag}
        blurOnSubmit={false}
        returnKeyType="done"
        autoCapitalize="none"
        style={{
          backgroundColor: palette.surface,
          borderColor: palette.border,
          borderWidth: 1,
          borderRadius: radius.sm,
          paddingHorizontal: spacing.md,
          paddingVertical: 10,
          color: palette.text,
          fontFamily: fontFamily.body,
          fontSize: 15,
        }}
      />
    </View>
  );
}
