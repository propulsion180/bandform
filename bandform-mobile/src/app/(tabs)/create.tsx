import React, { useState } from "react";
import { View } from "react-native";
import { useRouter } from "expo-router";
import { useMutation } from "@apollo/client/react";
import {
  CREATE_BAND,
  CREATE_BAND_MEMBER,
  CREATE_RANDOMIZED_BAND,
} from "@/graphql/mutations";
import { useAuth } from "@/auth/AuthContext";
import TagInput from "@/components/TagInput";
import { Button, Card, Field, Screen, Txt } from "@/components/ui";
import { FIELD_MAX } from "@/constants/validation";
import { useTheme } from "@/theme/theme";

type Mode = "choose" | "manual" | "auto";

export default function BandCreator() {
  const { user } = useAuth();
  const router = useRouter();
  const { spacing } = useTheme();

  const [mode, setMode] = useState<Mode>("choose");
  const [name, setName] = useState("");
  const [description, setDescription] = useState("");
  const [city, setCity] = useState(user?.city ?? "");
  const [country, setCountry] = useState(user?.country ?? "");
  const [genres, setGenres] = useState<string[]>([]);
  const [instruments, setInstruments] = useState<string[]>([]);
  const [yourInstrument, setYourInstrument] = useState("");
  const [yourRole, setYourRole] = useState("");
  const [searchDepth, setSearchDepth] = useState("3");
  const [result, setResult] = useState<{ id: string; members: number; open: number } | null>(null);

  const [createBand, { loading: creatingManual }] = useMutation(CREATE_BAND);
  const [createBandMember] = useMutation(CREATE_BAND_MEMBER);
  const [createRandomizedBand, { loading: creatingAuto }] = useMutation(CREATE_RANDOMIZED_BAND);

  if (!user) return null;

  const goToBand = (bandId: string) =>
    router.push({ pathname: "/band/[id]", params: { id: bandId } });

  const handleManual = async () => {
    if (!name.trim()) return;
    const response = await createBand({
      variables: { name, description, city, country, genres },
    });
    const bandId = response.data?.createBand.id;
    if (bandId) {
      await createBandMember({
        variables: {
          bID: bandId,
          uID: user.id,
          instrumentNames: yourInstrument ? [yourInstrument] : [],
          role: yourRole || yourInstrument,
        },
      });
      goToBand(bandId);
    }
  };

  const handleAuto = async () => {
    if (!name.trim() || !yourInstrument.trim()) return;
    const response = await createRandomizedBand({
      variables: {
        yourUID: user.id,
        yourInstrument,
        yourRole: yourRole || null,
        name,
        instruments,
        city,
        country,
        genres,
        description,
        instrumentSearchDepth: parseInt(searchDepth, 10) || 1,
      },
    });
    const band = response.data?.randomizedBandCreator;
    if (band) {
      setResult({
        id: band.id,
        members: band.members.length,
        open: band.openPositions.length,
      });
    }
  };

  if (result) {
    return (
      <Screen scroll>
        <Card>
          <Txt variant="title">Band created!</Txt>
          <Txt variant="muted">
            {result.members} member{result.members === 1 ? "" : "s"} auto-added,{" "}
            {result.open} position{result.open === 1 ? "" : "s"} still open.
          </Txt>
          <Button title="Go to your band" onPress={() => goToBand(result.id)} />
        </Card>
      </Screen>
    );
  }

  if (mode === "choose") {
    return (
      <Screen scroll>
        <Txt variant="title">Create a band</Txt>
        <Card>
          <Txt variant="heading">Manual</Txt>
          <Txt variant="muted">
            Create the band yourself, then invite or accept members one at a time.
          </Txt>
          <Button title="Start manually" onPress={() => setMode("manual")} />
        </Card>
        <Card>
          <Txt variant="heading">Automatic</Txt>
          <Txt variant="muted">
            Tell us the instruments and genres you want — we&apos;ll assemble a
            band from musicians open to joining.
          </Txt>
          <Button title="Start automatic" onPress={() => setMode("auto")} />
        </Card>
      </Screen>
    );
  }

  return (
    <Screen scroll>
      <View style={{ flexDirection: "row", justifyContent: "space-between", alignItems: "center" }}>
        <Txt variant="title">
          {mode === "manual" ? "Create a band" : "Automatic creator"}
        </Txt>
        <Button title="Back" variant="text" onPress={() => setMode("choose")} />
      </View>

      <View style={{ gap: spacing.md }}>
        <Field label="Band name" value={name} onChangeText={setName} maxLength={FIELD_MAX.bandName} />
        <Field
          label="Description"
          value={description}
          onChangeText={setDescription}
          maxLength={FIELD_MAX.bandDescription}
          multiline
        />
        <Field label="City" value={city} onChangeText={setCity} maxLength={FIELD_MAX.city} />
        <Field label="Country" value={country} onChangeText={setCountry} maxLength={FIELD_MAX.country} />
        <TagInput label="Genres" values={genres} onChange={setGenres} placeholder="Type a genre, press Enter" />
        <Field label="Instrument you'll play" value={yourInstrument} onChangeText={setYourInstrument} />
        <Field
          label="Your role (optional)"
          value={yourRole}
          onChangeText={setYourRole}
          maxLength={FIELD_MAX.role}
        />

        {mode === "manual" ? (
          <Button
            title={creatingManual ? "Creating…" : "Create band"}
            onPress={handleManual}
            loading={creatingManual}
          />
        ) : (
          <>
            <TagInput
              label="Instruments you still need"
              values={instruments}
              onChange={setInstruments}
              placeholder="Type an instrument, press Enter"
            />
            <Field
              label="Candidates to consider per instrument"
              value={searchDepth}
              onChangeText={(t) => setSearchDepth(t.replace(/[^0-9]/g, ""))}
              keyboardType="number-pad"
            />
            <Button
              title={creatingAuto ? "Assembling band…" : "Create band automatically"}
              onPress={handleAuto}
              loading={creatingAuto}
            />
          </>
        )}
      </View>
    </Screen>
  );
}
