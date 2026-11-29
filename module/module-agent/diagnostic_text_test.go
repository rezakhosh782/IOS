package main

import (
	"bytes"
	"strings"
	"testing"
)

func TestDiagnosticLocalizationDoesNotMutatePayload(t *testing.T) {
	original := "error=\u9519\u8bef code=42"
	fields := map[string]string{"detail": original}
	d := &debugLog{}
	d.add("test", "rx", original, original, fields)
	events, _, _ := d.snapshot(0, 1)
	if len(events) != 1 || events[0].Summary != "error=[external text] code=42" || events[0].Fields["detail"] != "error=[external text] code=42" {
		t.Fatalf("diagnostic data was not filtered: %+v", events)
	}
	if fields["detail"] != original {
		t.Fatal("logging mutated the caller's data")
	}
	if strings.ContainsRune(events[0].Payload, '\u9519') {
		t.Fatal("CJK leaked into diagnostics")
	}
}

func TestDiagnosticWriter(t *testing.T) {
	var output bytes.Buffer
	input := []byte("ready \U00020000 خطا\n")
	n, err := (diagnosticWriter{&output}).Write(input)
	if err != nil || n != len(input) {
		t.Fatalf("writer contract: %d %v", n, err)
	}
	if output.String() != "ready [external text] خطا\n" {
		t.Fatal(output.String())
	}
}
