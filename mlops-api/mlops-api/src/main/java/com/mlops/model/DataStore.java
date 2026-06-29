package com.mlops.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Singleton in-memory data store.
 * Replaces a database using HashMap / ArrayList as required by the coursework spec.
 */
public class DataStore {

    private static final DataStore INSTANCE = new DataStore();

    // Primary collections
    private final Map<String, MLWorkspace>        workspaces = new HashMap<>();
    private final Map<String, MachineLearningModel> models   = new HashMap<>();
    // modelId -> list of metrics
    private final Map<String, List<EvaluationMetric>> metrics = new HashMap<>();

    private DataStore() {
        seed();
    }

    public static DataStore getInstance() {
        return INSTANCE;
    }

    // ------------------------------------------------------------------ //
    //  Workspace helpers
    // ------------------------------------------------------------------ //

    public Map<String, MLWorkspace> getWorkspaces() { return workspaces; }

    public MLWorkspace getWorkspace(String id) { return workspaces.get(id); }

    public void putWorkspace(MLWorkspace ws) { workspaces.put(ws.getId(), ws); }

    public boolean deleteWorkspace(String id) {
        if (!workspaces.containsKey(id)) return false;
        workspaces.remove(id);
        return true;
    }

    // ------------------------------------------------------------------ //
    //  Model helpers
    // ------------------------------------------------------------------ //

    public Map<String, MachineLearningModel> getModels() { return models; }

    public MachineLearningModel getModel(String id) { return models.get(id); }

    public void putModel(MachineLearningModel m) { models.put(m.getId(), m); }

    // ------------------------------------------------------------------ //
    //  Metric helpers
    // ------------------------------------------------------------------ //

    public List<EvaluationMetric> getMetricsForModel(String modelId) {
        return metrics.getOrDefault(modelId, new ArrayList<>());
    }

    public void addMetric(String modelId, EvaluationMetric metric) {
        metrics.computeIfAbsent(modelId, k -> new ArrayList<>()).add(metric);
    }

    // ------------------------------------------------------------------ //
    //  Seed data
    // ------------------------------------------------------------------ //

    private void seed() {
        MLWorkspace ws1 = new MLWorkspace("WSVISION-01", "Computer Vision Lab", 500);
        MLWorkspace ws2 = new MLWorkspace("WSNLP-02", "NLP Research Team", 300);
        workspaces.put(ws1.getId(), ws1);
        workspaces.put(ws2.getId(), ws2);

        MachineLearningModel m1 = new MachineLearningModel(
                "MOD-8832", "TensorFlow", "DEPLOYED", 0.91, "WSVISION-01");
        MachineLearningModel m2 = new MachineLearningModel(
                "MOD-4411", "PyTorch", "TRAINING", 0.75, "WSNLP-02");
        MachineLearningModel m3 = new MachineLearningModel(
                "MOD-0001", "Scikit-Learn", "DEPRECATED", 0.62, "WSVISION-01");
        models.put(m1.getId(), m1);
        models.put(m2.getId(), m2);
        models.put(m3.getId(), m3);

        ws1.getModelIds().add(m1.getId());
        ws1.getModelIds().add(m3.getId());
        ws2.getModelIds().add(m2.getId());
    }
}
