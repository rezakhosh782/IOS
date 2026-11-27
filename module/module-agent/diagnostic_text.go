package main

import (
	"io"
	"strings"
)

// Only diagnostic output is filtered. RPC payloads and SMS content stay unchanged.
func diagnosticText(value string) string {
	var result strings.Builder
	hidden := false
	for _, c := range value {
		cjk := (c >= 0x2E80 && c <= 0x9FFF) || (c >= 0xF900 && c <= 0xFAFF) || (c >= 0x20000 && c <= 0x323AF)
		if cjk {
			if !hidden {
				result.WriteString("[external text]")
			}
		} else {
			result.WriteRune(c)
		}
		hidden = cjk
	}
	return result.String()
}

type diagnosticWriter struct{ output io.Writer }

func (w diagnosticWriter) Write(p []byte) (int, error) {
	_, err := io.WriteString(w.output, diagnosticText(string(p)))
	if err != nil {
		return 0, err
	}
	return len(p), nil
}
