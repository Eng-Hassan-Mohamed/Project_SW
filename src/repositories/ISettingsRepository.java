package repositories;

import models.SystemSettings;

/**
 * Abstraction for system settings persistence (DIP).
 */
public interface ISettingsRepository {
    SystemSettings get();
    void save(SystemSettings settings, int updatedByUserId);
}
