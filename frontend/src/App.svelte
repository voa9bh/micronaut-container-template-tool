<script>
  import { onMount } from 'svelte'
  import boschBg from './assets/boschBackground.svg'

  let templates = $state([])
  let selectedTemplate = $state(null)
  let requiredParams = $state({})
  let paramValues = $state({})
  let loading = $state(false)
  let error = $state(null)
  let allParamsFilled = $state(false)
  let showSuccess = $state(false)
  let successProjectName = $state('')

  onMount(async () => {
    await fetchTemplates()
  })

  async function fetchTemplates() {
    try {
      loading = true
      error = null
      const response = await fetch('/api/templates')
      templates = await response.json()
    } catch (err) {
      error = `Failed to load templates: ${err.message}`
      console.error(err)
    } finally {
      loading = false
    }
  }

  async function selectTemplate(template) {
    selectedTemplate = template
    requiredParams = {}
    paramValues = {}
    allParamsFilled = false

    try {
      loading = true
      error = null
      const response = await fetch(`/api/requiredParams?filename=${encodeURIComponent(template.path)}`)
      requiredParams = await response.json()

      // Initialize paramValues with default values
      paramValues = {}
      for (const [key, config] of Object.entries(requiredParams)) {
        paramValues[key] = config.defaultValue || ''
      }
      checkAllParamsFilled()
    } catch (err) {
      error = `Failed to load parameters: ${err.message}`
      console.error(err)
    } finally {
      loading = false
    }
  }

  function checkAllParamsFilled() {
    allParamsFilled = Object.entries(requiredParams).every(([key, config]) => {
      const value = paramValues[key]
      return value && value.trim() !== ''
    })
  }

  function updateParam(key, value) {
    paramValues[key] = value
    checkAllParamsFilled()
  }

  async function downloadProject() {
    try {
      loading = true
      error = null

      // Convert to Groovy map format: [key: "value", key2: "value2"]
      const paramsStr = '[' + Object.entries(paramValues)
        .map(([key, value]) => `${key}: "${value.replace(/"/g, '\\"')}"`)
        .join(', ') + ']'

      const params = new URLSearchParams({
        sourceFile: selectedTemplate.filename,
        params: paramsStr
      })

      const response = await fetch(`/api/processTemplates?${params}`)
      if (!response.ok) {
        throw new Error(`API error: ${response.statusText}`)
      }

      const blob = await response.blob()
      const url = window.URL.createObjectURL(blob)
      const a = document.createElement('a')
      a.href = url
      a.download = `${paramValues.projectName || 'project'}.zip`
      document.body.appendChild(a)
      a.click()
      window.URL.revokeObjectURL(url)
      document.body.removeChild(a)

      // Show success page
      successProjectName = paramValues.projectName || 'project'
      showSuccess = true
    } catch (err) {
      error = `Failed to download project: ${err.message}`
      console.error(err)
    } finally {
      loading = false
    }
  }

  function downloadAnother() {
    showSuccess = false
    selectedTemplate = null
    requiredParams = {}
    paramValues = {}
    allParamsFilled = false
  }

  function goBack() {
    selectedTemplate = null
    requiredParams = {}
    paramValues = {}
    allParamsFilled = false
  }
</script>

<div class="page-wrapper">
  <div class="bosch-header">
    <img src={boschBg} alt="Bosch" />
  </div>

  <div class="container">
    <h1>Container Template Tool</h1>

    {#if error}
      <div class="error-message">
        {error}
      </div>
    {/if}

    {#if showSuccess}
      <!-- Success Page -->
      <div class="section success-section">
        <div class="success-icon">✓</div>
        <h2>Project Created Successfully!</h2>
        <p class="success-message">
          Your project <strong>{successProjectName}</strong> has been generated and downloaded.
        </p>
        <div class="success-details">
          <p>The zip file contains your complete project setup and is ready to use.</p>
        </div>
        <div class="action-buttons">
          <button class="primary-btn" onclick={downloadAnother}>
            Create Another Project
          </button>
        </div>
      </div>
    {:else if !selectedTemplate}
      <!-- Step 1: Template Selection -->
      <div class="section">
        <h2>Step 1: Select a Template</h2>
        {#if loading}
          <p class="loading">Loading templates...</p>
        {:else if templates.length === 0}
          <p class="no-data">No templates available</p>
        {:else}
          <div class="template-grid">
            {#each templates as template (template.name)}
              <button class="template-card" onclick={() => selectTemplate(template)}>
                <div class="template-name">{template.name}</div>
                <div class="template-path">{template.description}</div>
              </button>
            {/each}
          </div>
        {/if}
      </div>
    {:else}
      <!-- Step 2 & 3: Parameter Input and Download -->
      <div class="section">
        <div class="header-bar">
          <h2>Step 2 & 3: Configure Parameters</h2>
          <button class="back-btn" onclick={goBack} disabled={loading}>← Back</button>
        </div>

        <div class="selected-template">
          <p><strong>Selected Template:</strong> {selectedTemplate.name} ({selectedTemplate.filename})</p>
        </div>

        {#if loading}
          <p class="loading">Loading parameters...</p>
        {:else if Object.keys(requiredParams).length === 0}
          <p class="no-data">No parameters required</p>
        {:else}
          <div class="params-form">
            {#each Object.entries(requiredParams) as [paramKey, paramConfig] (paramKey)}
              <div class="form-group">
                <label for={paramKey}>
                  <div class="label-text">
                    {paramKey}
                    {#if paramConfig.description}
                      <span class="description">— {paramConfig.description}</span>
                    {/if}
                  </div>
                </label>
                <input
                  id={paramKey}
                  type="text"
                  bind:value={paramValues[paramKey]}
                  placeholder={paramConfig.defaultValue || `Enter ${paramKey}`}
                  onchange={() => checkAllParamsFilled()}
                  oninput={() => updateParam(paramKey, paramValues[paramKey])}
                />
              </div>
            {/each}
          </div>
        {/if}

        <div class="action-buttons">
          <button class="download-btn" onclick={downloadProject} disabled={!allParamsFilled || loading}>
            {loading ? 'Processing...' : 'Download Project'}
          </button>
        </div>
      </div>
    {/if}
  </div>
</div>

<style>
  .page-wrapper {
    display: flex;
    flex-direction: column;
    min-height: 100vh;
    background: #fff;
  }

  .bosch-header {
    height: 8px;
    background: #fff;
    display: flex;
    align-items: center;
    overflow: hidden;
    flex-shrink: 0;
    width: 100%;
  }

  .bosch-header img {
    height: 8px;
    width: 100%;
    object-fit: cover;
  }

  .container {
    flex: 1;
    max-width: 900px;
    margin: 0 auto;
    padding: 2rem;
    font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Oxygen, Ubuntu, Cantarell, sans-serif;
    width: 100%;
  }

  h1 {
    color: #333;
    text-align: center;
    margin-bottom: 2rem;
  }

  h2 {
    color: #444;
    margin-bottom: 1.5rem;
  }

  .section {
    background: #f9f9f9;
    border-radius: 8px;
    padding: 2rem;
    box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
  }

  .success-section {
    background: linear-gradient(135deg, #f0f9f7 0%, #f0f4fa 100%);
    border: 2px solid #4a90e2;
    text-align: center;
    padding: 3rem 2rem;
  }

  .success-icon {
    font-size: 5rem;
    color: #05a363;
    margin-bottom: 1rem;
    font-weight: bold;
  }

  .success-message {
    font-size: 1.2rem;
    color: #333;
    margin: 1rem 0;
  }

  .success-details {
    background: white;
    padding: 1.5rem;
    border-radius: 6px;
    margin: 2rem 0;
    color: #666;
  }

  .error-message {
    background-color: #fee;
    color: #c00;
    padding: 1rem;
    border-radius: 6px;
    margin-bottom: 1rem;
    border-left: 4px solid #c00;
  }

  .loading {
    text-align: center;
    color: #666;
    font-style: italic;
  }

  .no-data {
    text-align: center;
    color: #999;
  }

  .template-grid {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(250px, 1fr));
    gap: 1rem;
  }

  .template-card {
    background: white;
    border: 2px solid #ddd;
    border-radius: 6px;
    padding: 1.5rem;
    cursor: pointer;
    transition: all 0.2s ease;
    text-align: left;
  }

  .template-card:hover {
    border-color: #4a90e2;
    box-shadow: 0 2px 8px rgba(74, 144, 226, 0.15);
    transform: translateY(-2px);
  }

  .template-name {
    font-weight: 600;
    color: #333;
    margin-bottom: 0.5rem;
    font-size: 1rem;
  }

  .template-path {
    color: #666;
    font-size: 0.85rem;
    word-break: break-all;
  }

  .header-bar {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 1.5rem;
  }

  .back-btn {
    padding: 0.6rem 1.2rem;
    background: #e8e8e8;
    border: 1px solid #ccc;
    border-radius: 4px;
    cursor: pointer;
    font-size: 0.9rem;
    transition: background 0.2s ease;
  }

  .back-btn:hover:not(:disabled) {
    background: #d0d0d0;
  }

  .back-btn:disabled {
    opacity: 0.5;
    cursor: not-allowed;
  }

  .selected-template {
    background: white;
    color: #444;
    padding: 1rem;
    border-radius: 4px;
    margin-bottom: 1.5rem;
    border-left: 4px solid #4a90e2;
  }

  .params-form {
    display: flex;
    flex-direction: column;
    gap: 1.5rem;
    margin-bottom: 2rem;
  }

  .form-group {
    display: flex;
    flex-direction: column;
  }

  .label-text {
    display: flex;
    flex-direction: column;
    gap: 0.3rem;
    margin-bottom: 0.5rem;
  }

  label {
    font-weight: 600;
    color: #333;
    margin-bottom: 0.5rem;
  }

  .description {
    font-weight: 400;
    color: #666;
    font-size: 0.9rem;
  }

  input[type='text'] {
    padding: 0.8rem;
    border: 1px solid #ddd;
    border-radius: 4px;
    font-size: 1rem;
    transition: border-color 0.2s ease;
  }

  input[type='text']:focus {
    outline: none;
    border-color: #4a90e2;
    box-shadow: 0 0 0 3px rgba(74, 144, 226, 0.1);
  }

  .action-buttons {
    display: flex;
    gap: 1rem;
    justify-content: center;
  }

  .download-btn {
    padding: 1rem 2rem;
    background: #4a90e2;
    color: white;
    border: none;
    border-radius: 4px;
    font-size: 1rem;
    font-weight: 600;
    cursor: pointer;
    transition: background 0.2s ease;
  }

  .download-btn:hover:not(:disabled) {
    background: #357abd;
  }

  .download-btn:disabled {
    background: #ccc;
    cursor: not-allowed;
    opacity: 0.6;
  }

  .primary-btn {
    padding: 1rem 2rem;
    background: #05a363;
    color: white;
    border: none;
    border-radius: 4px;
    font-size: 1rem;
    font-weight: 600;
    cursor: pointer;
    transition: background 0.2s ease;
  }

  .primary-btn:hover {
    background: #048a52;
  }
</style>
