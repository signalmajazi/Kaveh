// Package xraymobile is a small gomobile binding around xray-core.
//
// Kaveh uses it to run one local "mixed" inbound (HTTP/SOCKS on 127.0.0.1) and route that
// traffic through the selected server. The Go side only starts and stops the instance and
// reports the version; every configuration decision is made in Kotlin and handed over as a
// complete Xray JSON document.
package xraymobile

import (
	"errors"
	"strings"
	"sync"

	"github.com/xtls/xray-core/core"
	_ "github.com/xtls/xray-core/main/distro/all"
)

var (
	mu       sync.Mutex
	instance *core.Instance
)

// Start boots xray-core with a complete JSON configuration. Any previously running
// instance is shut down first so there is never more than one core in the process.
func Start(configJSON string) error {
	mu.Lock()
	defer mu.Unlock()
	if instance != nil {
		_ = instance.Close()
		instance = nil
	}
	if strings.TrimSpace(configJSON) == "" {
		return errors.New("empty config")
	}
	inst, err := core.StartInstance("json", []byte(configJSON))
	if err != nil {
		return err
	}
	instance = inst
	return nil
}

// Stop shuts the running instance down, if any. Calling it twice is safe.
func Stop() error {
	mu.Lock()
	defer mu.Unlock()
	if instance == nil {
		return nil
	}
	err := instance.Close()
	instance = nil
	return err
}

// Version reports the embedded xray-core version.
func Version() string {
	return core.Version()
}
