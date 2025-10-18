# MC Prediction Market

A Minecraft plugin that creates interactive prediction markets using trading halls. Players can buy and sell shares on various predictions, with real-time odds and automatic market resolution.

## Features

- **Trading Halls**: Admins can create physical trading halls in-game
- **Real-time Markets**: Live odds and pricing using LMSR (Logarithmic Market Scoring Rule)
- **Interactive UI**: Click lecterns to trade or redeem shares
- **Visual Displays**: Signs show current odds and prices
- **Automatic Resolution**: Admins can resolve markets with outcomes
- **Emerald Economy**: Uses Minecraft emeralds as currency

## Screenshots

*Coming soon - add screenshots of trading halls and market displays*

## Installation

1. **Requirements**:
   - Minecraft Server 1.21.10+
   - Paper/Spigot server
   - Java 21

2. **Download**:
   - Download the latest JAR from [Releases](https://github.com/cjinghong/mc-prediction-market/releases)
   - Place `mc-prediction-market-*.jar` in your server's `plugins/` folder

3. **Start Server**:
   - Restart your server
   - The plugin will create its data folder automatically

## Building from Source

1. **Clone the repository**:
   ```bash
   git clone https://github.com/cjinghong/mc-prediction-market.git
   cd mc-prediction-market
   ```

2. **Build**:
   ```bash
   ./gradlew build
   ```

3. **Output**:
   - JAR file will be in `build/libs/mc-prediction-market-*.jar`

## Usage

### Admin Commands

| Command | Description | Permission |
|---------|-------------|------------|
| `/tradinghall create <id> <question>` | Create a new trading hall with market | `pm.admin` |
| `/tradinghall remove <id>` | Remove a trading hall | `pm.admin` |
| `/tradinghall list` | List all trading halls | `pm.admin` |
| `/tradinghall tp <id>` | Teleport to trading hall | `pm.admin` |
| `/tradinghall resolve <id> <YES\|NO>` | Resolve a market with outcome | `pm.admin` |

### Example Workflow

1. **Admin creates market**:
   ```
   /tradinghall create election-2024 "Will the incumbent win the election?"
   ```

2. **Players trade**:
   - Click lectern → Opens trading GUI
   - Buy YES shares at current price
   - Buy NO shares at current price
   - Sell existing shares

3. **Admin resolves**:
   ```
   /tradinghall resolve election-2024 YES
   ```

4. **Players redeem**:
   - Click lectern → Automatically redeems winning shares
   - Get 1 emerald per winning share

## Configuration

The plugin uses default settings that work out of the box. Configuration options:

- **LMSR Parameter**: `b = 30.0` (liquidity/temperature)
- **Starting Emeralds**: 32 emeralds for new players
- **Market Resolution**: 1 emerald per winning share

## Permissions

| Permission | Description | Default |
|------------|-------------|---------|
| `pm.use` | Use trading halls | `true` |
| `pm.admin` | Admin commands | `op` |

## Architecture

### Core Components

- **MarketService**: Core market logic and data persistence
- **TradingHallManager**: Physical hall creation and management
- **HallGUI**: Interactive trading interface
- **LMSREngine**: Logarithmic Market Scoring Rule implementation

### Data Storage

- **Markets**: Stored in `data/markets.json`
- **Positions**: Player share holdings
- **Ledger**: Emerald balances

## Development

### Project Structure

```
src/main/kotlin/dev/cjinghong/mcpm/
├── core/                    # Core market logic
│   ├── Domain.kt           # Data classes
│   ├── MarketService.kt    # Market operations
│   ├── Persistence.kt      # Data storage
│   └── engines/            # Market making algorithms
├── HallGUI.kt              # Trading interface
├── TradingHallManager.kt   # Hall management
├── TradingHallCommand.kt   # Admin commands
└── PredictionMarketPlugin.kt # Main plugin
```

### Building

```bash
# Clean build
./gradlew clean build

# Run tests
./gradlew test

# Create fat JAR
./gradlew jar
```
